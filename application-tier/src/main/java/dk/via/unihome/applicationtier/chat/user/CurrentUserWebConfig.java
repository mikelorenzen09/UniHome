package dk.via.unihome.applicationtier.chat.user;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

// Fills @CurrentUser parameters using the configured CurrentUserProvider.
@Configuration
public class CurrentUserWebConfig implements WebMvcConfigurer {
  private final CurrentUserProvider users;

  public CurrentUserWebConfig(CurrentUserProvider users) {
    this.users = users;
  }

  @Override
  public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
    resolvers.add(new HandlerMethodArgumentResolver() {
      @Override
      public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
            && (parameter.getParameterType() == int.class || parameter.getParameterType() == Integer.class);
      }

      @Override
      public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                    NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        return users.currentUserId(webRequest.getNativeRequest(HttpServletRequest.class));
      }
    });
  }
}
