package com.hotel_management;

import com.hotel_management.config.ProfileGuard;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class HotelManagementApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(HotelManagementApplication.class);
        /* Stops a start without dev or prod before anything else runs */
        application.addListeners(new ProfileGuard());
        application.run(args);
    }

}
