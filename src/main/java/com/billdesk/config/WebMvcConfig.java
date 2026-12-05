package com.billdesk.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final OnboardingInterceptor onboardingInterceptor;
    private final SubscriptionInterceptor subscriptionInterceptor;

    public WebMvcConfig(
            OnboardingInterceptor onboardingInterceptor,
            SubscriptionInterceptor subscriptionInterceptor) {
        this.onboardingInterceptor = onboardingInterceptor;
        this.subscriptionInterceptor = subscriptionInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(onboardingInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/css/**", "/js/**", "/images/**", "/error/**", "/login", "/register", "/forgot-password", "/reset-password", "/webhooks/**");

        registry.addInterceptor(subscriptionInterceptor)
                .addPathPatterns("/bills/**", "/items/**", "/customers/**");
    }
}
