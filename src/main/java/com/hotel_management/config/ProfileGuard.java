package com.hotel_management.config;

import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;

/* The server refuses to start without a chosen profile. It used to fall back to "dev", so a server
   started without SPRING_PROFILES_ACTIVE ran with the demo accounts, whose passwords are public, and an
   open database console. Checked as soon as the settings are read, before anything else starts, so this
   message is the one the operator sees. "mvnw spring-boot:run" still selects dev by itself (pom.xml) */
public class ProfileGuard implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        if (event.getEnvironment().getActiveProfiles().length == 0) {
            throw new IllegalStateException("No profile chosen. Start with --spring.profiles.active=dev "
                    + "for local work or set SPRING_PROFILES_ACTIVE=prod on a server");
        }
    }
}
