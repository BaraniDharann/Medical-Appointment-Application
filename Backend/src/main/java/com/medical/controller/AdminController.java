package com.medical.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medical.model.Appointment;
import com.medical.model.Doctor;
import com.medical.model.User;
import com.medical.repository.AppointmentRepository;
import com.medical.repository.DoctorRepository;
import com.medical.repository.UserRepository;
import com.medical.service.CloudinaryService;
import com.medical.util.ApiResponse;
import com.medical.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired private DoctorRepository doctorRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private CloudinaryService cloudinaryService;
    @Autowired private JwtUtil jwtUtil;

    @Value("${admin.email}")
    private String adminEmail;

    @Value("${admin.password}")
    private String adminPassword;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping("/admin-login")
    public Map<String, Object> adminLogin(@RequestBody Map<String, String> body) {
        try {
            String email = body.get("email");
            String password = body.get("password");
            if (adminEmail.equals(email) && adminPassword.equals(password)) {
                String token = jwtUtil.generateAdminToken(email, password);
                Map<String, Object> resp = ApiResponse.success("Login Successful");
                resp.put("token", token);
                return resp;
            }
            return ApiResponse.failure("Invalid Credentials");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure("Server Error");
        }
    }

    @GetMapping("/appoinments")
    public Map<String, Object> appoinmentList() {
        try {
            List<Appointment> appoinments = appointmentRepository.findAll();
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("appoinments", appoinments);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/cancel-appointment")
    public Map<String, Object> cancelAppointment(@RequestBody Map<String, String> body) {
        try {
            String appointmentId = body.get("appointmentId");
            Optional<Appointment> appointmentOpt = appointmentRepository.findById(appointmentId);
            if (appointmentOpt.isEmpty()) {
                return ApiResponse.failure("Appointment not found");
            }
            Appointment appointment = appointmentOpt.get();
            appointment.setCancelled(true);
            appointmentRepository.save(appointment);

            // release doctor slot
            Optional<Doctor> docOpt = doctorRepository.findById(appointment.getDocId());
            if (docOpt.isPresent()) {
                Doctor doc = docOpt.get();
                Map<String, List<String>> slotsBooked = doc.getSlotsBooked();
                if (slotsBooked != null && slotsBooked.get(appointment.getSlotDate()) != null) {
                    List<String> filtered = new ArrayList<>(slotsBooked.get(appointment.getSlotDate()));
                    filtered.removeIf(t -> t.equals(appointment.getSlotTime()));
                    slotsBooked.put(appointment.getSlotDate(), filtered);
                    doc.setSlotsBooked(slotsBooked);
                    doctorRepository.save(doc);
                }
            }
            return ApiResponse.success("Appointment cancelled successfully");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        try {
            List<Doctor> doctors = doctorRepository.findAll();
            List<User> users = userRepository.findAll();
            List<Appointment> appoinments = appointmentRepository.findAll();

            List<Appointment> latest = new ArrayList<>(appoinments);
            int from = Math.max(0, latest.size() - 5);
            latest = latest.subList(from, latest.size());
            Collections.reverse(latest);

            Map<String, Object> dashData = new LinkedHashMap<>();
            dashData.put("doctors", doctors.size());
            dashData.put("patients", users.size());
            dashData.put("appoinments", appoinments.size());
            dashData.put("latestAppoinments", latest);

            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("dashData", dashData);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping(value = "/update-doctor", consumes = {"multipart/form-data"})
    public Map<String, Object> updateDoctor(
            @RequestParam("doctorId") String doctorId,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "speciality", required = false) String speciality,
            @RequestParam(value = "degree", required = false) String degree,
            @RequestParam(value = "experience", required = false) String experience,
            @RequestParam(value = "about", required = false) String about,
            @RequestParam(value = "fees", required = false) String fees,
            @RequestParam(value = "address", required = false) String address,
            @RequestParam(value = "available", required = false) String available,
            @RequestParam(value = "Image", required = false) MultipartFile imageFile
    ) {
        try {
            Optional<Doctor> docOpt = doctorRepository.findById(doctorId);
            if (docOpt.isEmpty()) {
                return ApiResponse.failure("Doctor not found");
            }
            Doctor doc = docOpt.get();
            if (name != null) doc.setName(name);
            if (email != null) doc.setEmail(email);
            if (speciality != null) doc.setSpeciality(speciality);
            if (degree != null) doc.setDegree(degree);
            if (experience != null) doc.setExperience(experience);
            if (about != null) doc.setAbout(about);
            if (fees != null) doc.setFees(Double.parseDouble(fees));
            if (address != null) {
                Object addr = objectMapper.readValue(address, Object.class);
                doc.setAddress(addr);
            }
            if (available != null) doc.setAvailable(Boolean.parseBoolean(available));

            if (imageFile != null && !imageFile.isEmpty()) {
                String imageUrl = cloudinaryService.uploadImage(imageFile);
                doc.setImage(imageUrl);
            }
            doctorRepository.save(doc);
            return ApiResponse.success("Doctor updated successfully");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/delete-doctor")
    public Map<String, Object> deleteDoctor(@RequestBody Map<String, String> body) {
        try {
            String doctorId = body.get("doctorId");
            doctorRepository.deleteById(doctorId);
            return ApiResponse.success("Doctor deleted successfully");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }
}
