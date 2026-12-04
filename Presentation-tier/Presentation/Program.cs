using Presentation.Components;
using Presentation.Services;
using Microsoft.AspNetCore.Authentication;
using Microsoft.AspNetCore.Authentication.Cookies;
using Microsoft.AspNetCore.Antiforgery;
using System.Net.Http.Json;
using System.Security.Claims;

var builder = WebApplication.CreateBuilder(args);

// Add services to the container.
builder.Services.AddRazorComponents()
    .AddInteractiveServerComponents();

builder.Services.AddHttpClient<ListingService>(client =>
    client.BaseAddress = new Uri(builder.Configuration["ApplicationTier:BaseUrl"]!));
builder.Services.AddHttpClient<BuildingAnnouncementService>(client =>
    client.BaseAddress = new Uri(builder.Configuration["ApplicationTier:BaseUrl"]!));
builder.Services.AddHttpClient<SavedListingService>(client =>
    client.BaseAddress = new Uri(builder.Configuration["ApplicationTier:BaseUrl"]!));
builder.Services.AddHttpClient<LeaseService>(client =>
    client.BaseAddress = new Uri(builder.Configuration["ApplicationTier:BaseUrl"]!));

// Chat: REST client, per-tab chat state, the shared event registry, and the RabbitMQ subscriber.
builder.Services.AddScoped<ICurrentUser, CurrentUser>();
builder.Services.AddHttpClient<IChatApi, ChatApiClient>(client =>
    client.BaseAddress = new Uri(builder.Configuration["ApplicationTier:BaseUrl"]!));
builder.Services.AddScoped<ChatSession>();
builder.Services.AddSingleton<ChatNotifier>();
builder.Services.AddSingleton<IChatEvents>(sp => sp.GetRequiredService<ChatNotifier>());
builder.Services.AddSingleton<IChatEventSink>(sp => sp.GetRequiredService<ChatNotifier>());
builder.Services.AddHostedService<ChatEventSubscriber>();

builder.Services.AddAuthentication(CookieAuthenticationDefaults.AuthenticationScheme).AddCookie(options =>
{
    options.ExpireTimeSpan = TimeSpan.FromDays(36500);
    options.SlidingExpiration = false;
    options.LoginPath = "/login";
    options.AccessDeniedPath = "/access-denied";
});
builder.Services.AddAuthorization(options =>
{
    options.AddPolicy("Tenant", policy => policy.RequireRole("TENANT"));
    options.AddPolicy("Landlord", policy => policy.RequireRole("LANDLORD"));
});
builder.Services.AddCascadingAuthenticationState();
builder.Services.AddHttpClient("auth", client =>
    client.BaseAddress = new Uri(builder.Configuration["ApplicationTier:BaseUrl"]!));

var app = builder.Build();

// Configure the HTTP request pipeline.
if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Error", createScopeForErrors: true);
    // The default HSTS value is 30 days. You may want to change this for production scenarios, see https://aka.ms/aspnetcore-hsts.
    app.UseHsts();
}

app.UseStatusCodePagesWithReExecute("/not-found", createScopeForStatusCodePages: true);
app.UseHttpsRedirection();

app.UseAuthentication();
app.UseAuthorization();
app.UseAntiforgery();

app.MapPost("/auth/register", async (HttpContext context, IAntiforgery antiforgery, IHttpClientFactory clients) =>
{
    await antiforgery.ValidateRequestAsync(context);
    var form = await context.Request.ReadFormAsync();
    if (form["password"] != form["confirmPassword"])
        return Results.Redirect("/register?error=password");
    var studentStatus = form["studentStatus"] == "true";
    if (form["role"] == "TENANT" && !studentStatus)
        return Results.Redirect("/register?error=student");
    var request = new { email = form["email"].ToString(), password = form["password"].ToString(),
        firstName = form["firstName"].ToString(), lastName = form["lastName"].ToString(),
        phone = form["phone"].ToString(), role = form["role"].ToString(), studentStatus };
    try
    {
        var response = await clients.CreateClient("auth").PostAsJsonAsync("api/auth/register", request);
        if (response.StatusCode == System.Net.HttpStatusCode.Conflict) return Results.Redirect("/register?error=email");
        return Results.Redirect(response.IsSuccessStatusCode ? "/login?registered=yes" : "/register?error=details");
    }
    catch (HttpRequestException) { return Results.Redirect("/register?error=connection"); }
});

app.MapPost("/auth/login", async (HttpContext context, IAntiforgery antiforgery, IHttpClientFactory clients) =>
{
    await antiforgery.ValidateRequestAsync(context);
    var form = await context.Request.ReadFormAsync();
    try
    {
        var response = await clients.CreateClient("auth").PostAsJsonAsync("api/auth/login",
            new { email = form["email"].ToString(), password = form["password"].ToString() });
        if (response.StatusCode == System.Net.HttpStatusCode.Unauthorized) return Results.Redirect("/login?error=invalid");
        if (!response.IsSuccessStatusCode) return Results.Redirect("/login?error=connection");
        var user = await response.Content.ReadFromJsonAsync<LoginUser>();
        if (user is null) return Results.Redirect("/login?error=connection");
        var claims = new[] { new Claim(ClaimTypes.NameIdentifier, user.Id.ToString()),
            new Claim(ClaimTypes.Name, user.FirstName), new Claim(ClaimTypes.Email, user.Email),
            new Claim(ClaimTypes.Role, user.Role) };
        var principal = new ClaimsPrincipal(new ClaimsIdentity(claims, CookieAuthenticationDefaults.AuthenticationScheme));
        await context.SignInAsync(CookieAuthenticationDefaults.AuthenticationScheme, principal,
            new AuthenticationProperties { IsPersistent = true });
        return Results.Redirect("/listings");
    }
    catch (HttpRequestException) { return Results.Redirect("/login?error=connection"); }
});

app.MapPost("/auth/logout", async (HttpContext context, IAntiforgery antiforgery) =>
{
    await antiforgery.ValidateRequestAsync(context);
    await context.SignOutAsync(CookieAuthenticationDefaults.AuthenticationScheme);
    return Results.Redirect("/listings");
});

app.MapGet("/listing-images/{listingId:int}/{imageId:int}", async (int listingId, int imageId, ListingService listings) =>
{
    var image = await listings.GetImageAsync(listingId, imageId);
    return image is null ? Results.NotFound() : Results.File(image.Data, image.ContentType);
});

app.MapStaticAssets();
app.MapRazorComponents<App>()
    .AddInteractiveServerRenderMode();

app.Run();
record LoginUser(int Id, string Email, string FirstName, string LastName, string Role);
