using System.Text.Json;
using Presentation.Models;
using RabbitMQ.Client;
using RabbitMQ.Client.Events;

namespace Presentation.Services;

// Subscribes this Blazor server to the chat fanout exchange with its own temporary queue,
// and hands each event to IChatEventSink. The message type says which event it is; chat messages have none.
public sealed class ChatEventSubscriber(IChatEventSink sink, IConfiguration config,
    ILogger<ChatEventSubscriber> log) : BackgroundService
{
    private static readonly JsonSerializerOptions Json = new(JsonSerializerDefaults.Web);
    private const string NotificationsCreated = "NotificationsCreated";

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        var factory = new ConnectionFactory
        {
            HostName = config["RabbitMq:HostName"] ?? "localhost",
            AutomaticRecoveryEnabled = false // reconnect is handled by the loop below
        };
        var exchange = config["RabbitMq:Exchange"] ?? "unihome.chat.events";

        while (!stoppingToken.IsCancellationRequested)
        {
            try
            {
                await using var connection = await factory.CreateConnectionAsync(stoppingToken);
                await using var channel = await connection.CreateChannelAsync(cancellationToken: stoppingToken);

                var closed = new TaskCompletionSource();
                connection.ConnectionShutdownAsync += (_, _) =>
                {
                    closed.TrySetResult();
                    return Task.CompletedTask;
                };

                // Same declaration as the publisher, so the start order of the tiers does not matter.
                await channel.ExchangeDeclareAsync(exchange, ExchangeType.Fanout, durable: true,
                    autoDelete: false, cancellationToken: stoppingToken);
                // Server-named, exclusive, auto-delete queue: one per running Blazor server.
                var queue = await channel.QueueDeclareAsync(queue: "", durable: false, exclusive: true,
                    autoDelete: true, cancellationToken: stoppingToken);
                await channel.QueueBindAsync(queue.QueueName, exchange, routingKey: "",
                    cancellationToken: stoppingToken);

                var consumer = new AsyncEventingBasicConsumer(channel);
                consumer.ReceivedAsync += async (_, delivery) =>
                {
                    try
                    {
                        if (delivery.BasicProperties.Type == NotificationsCreated)
                        {
                            var n = JsonSerializer.Deserialize<NotificationsCreatedEvent>(delivery.Body.Span, Json);
                            if (n is not null) await sink.DeliverAsync(n);
                        }
                        else
                        {
                            var e = JsonSerializer.Deserialize<MessageSentEvent>(delivery.Body.Span, Json);
                            if (e is not null) await sink.DeliverAsync(e);
                        }
                    }
                    catch (JsonException ex)
                    {
                        log.LogWarning(ex, "Ignoring malformed event");
                    }
                };
                // autoAck: events are only hints, the database is the source of truth.
                await channel.BasicConsumeAsync(queue.QueueName, autoAck: true, consumer, stoppingToken);
                log.LogInformation("Listening for chat events on queue {Queue}", queue.QueueName);

                await sink.ResyncAllAsync();
                await closed.Task.WaitAsync(stoppingToken);
                log.LogWarning("RabbitMQ connection closed; live chat updates paused");
            }
            catch (OperationCanceledException) when (stoppingToken.IsCancellationRequested)
            {
                break;
            }
            catch (Exception ex)
            {
                log.LogWarning("RabbitMQ unavailable ({Message}); live chat updates paused", ex.Message);
            }

            try
            {
                await Task.Delay(TimeSpan.FromSeconds(5), stoppingToken);
            }
            catch (OperationCanceledException)
            {
                break;
            }
        }
    }
}
