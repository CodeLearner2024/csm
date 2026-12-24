package com.clubsport.config;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoginImageController {

    @GetMapping(value = "/images/login.jpg", produces = MediaType.IMAGE_JPEG_VALUE)
    public Resource loginImage() {
        return new ClassPathResource("static/images/image.jpg");
    }
}
