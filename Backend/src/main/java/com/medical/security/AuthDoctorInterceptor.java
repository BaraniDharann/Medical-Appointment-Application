package com.medical.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medical.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.HashMap;
import java.util.Map;

@Component
public class AuthDoctorInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        try {
            String dtoken = request.getHeader("dtoken");
            if (dtoken == null || dtoken.isBlank()) {
                writeError(response, "Not Authorized Login Again");
                return false;
            }
            Claims claims = jwtUtil.parseToken(dtoken);
            Object id = claims.get("id");
            if (id != null) {
                request.setAttribute("docId", id.toString());
            }
            return true;
        } catch (Exception e) {
            writeError(response, e.getMessage());
            return false;
        }
    }

    private void writeError(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, Object> body = new HashMap<>();
        body.put("success", false);
        body.put("message", message);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
