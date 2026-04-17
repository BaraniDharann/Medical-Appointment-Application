package com.medical.config;

import com.medical.security.AuthDoctorInterceptor;
import com.medical.security.AuthUserInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcInterceptorConfig implements WebMvcConfigurer {

    @Autowired
    private AuthUserInterceptor authUserInterceptor;

    @Autowired
    private AuthDoctorInterceptor authDoctorInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // user/admin token interceptor (uses 'token' or 'atoken' header)
        registry.addInterceptor(authUserInterceptor)
                .addPathPatterns(
                        // user routes
                        "/api/user/getprofile",
                        "/api/user/update-profile",
                        "/api/user/bookappoinment",
                        "/api/user/appoinments",
                        "/api/user/cancelappoinment",
                        "/api/user/razorpayment",
                        "/api/user/verifypayment",
                        // admin routes (in node, admin uses authuser)
                        "/api/admin/add-doctor",
                        "/api/admin/all-doctors",
                        "/api/admin/change-avaliablity",
                        "/api/admin/appoinments",
                        "/api/admin/cancel-appointment",
                        "/api/admin/dashboard",
                        "/api/admin/update-doctor",
                        "/api/admin/delete-doctor"
                );

        // doctor token interceptor (uses 'dtoken' header)
        registry.addInterceptor(authDoctorInterceptor)
                .addPathPatterns(
                        "/api/doctor/appointments",
                        "/api/doctor/complete-appointment",
                        "/api/doctor/cancel-appointment",
                        "/api/doctor/dashboard",
                        "/api/doctor/profile",
                        "/api/doctor/update-profile"
                );
    }
}
