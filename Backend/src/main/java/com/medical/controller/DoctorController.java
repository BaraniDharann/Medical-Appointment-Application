package com.medical.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medical.model.Appointment;
import com.medical.model.Doctor;
import com.medical.repository.AppointmentRepository;
import com.medical.repository.DoctorRepository;
import com.medical.service.CloudinaryService;
import com.medical.util.ApiResponse;
import com.medical.util.JwtUtil;
import com.medical.util.ValidationUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
public class DoctorController {

    @Autowired private DoctorRepository doctorRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private CloudinaryService cloudinaryService;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private JwtUtil jwtUtil;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Admin route for adding doctor (mounted on /api/admin/add-doctor in node)
    @PostMapping(value = "/api/admin/add-doctor", consumes = {"multipart/form-data"})
    public Map<String, Object> addDoctor(
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam("speciality") String speciality,
            @RequestParam("degree") String degree,
            @RequestParam("experience") String experience,
            @RequestParam("about") String about,
            @RequestParam("fees") String fees,
            @RequestParam("address") String address,
            @RequestParam(value = "Image", required = false) MultipartFile imageFile
    ) {
        try {
            if (name == null || email == null || password == null || speciality == null || degree == null
                    || experience == null || about == null || fees == null || address == null || imageFile == null || imageFile.isEmpty()) {
                return ApiResponse.failure("All fields are required");
            }
            if (!ValidationUtil.isEmail(email)) {
                return ApiResponse.failure("Invalid email format");
            }
            if (!ValidationUtil.isStrongPassword(password)) {
                return ApiResponse.failure("Password is not strong enough. It should be at least 8 characters long and include uppercase letters, lowercase letters, numbers, and symbols.");
            }
            if (doctorRepository.findByEmail(email).isPresent()) {
                return ApiResponse.failure("Doctor with this email already exists");
            }
            String hashed = passwordEncoder.encode(password);
            String imageUrl = cloudinaryService.uploadImage(imageFile);

            Doctor doctor = new Doctor();
            doctor.setName(name);
            doctor.setEmail(email);
            doctor.setPassword(hashed);
            doctor.setImage(imageUrl);
            doctor.setSpeciality(speciality);
            doctor.setDegree(degree);
            doctor.setExperience(experience);
            doctor.setAbout(about);
            doctor.setFees(Double.parseDouble(fees));
            Object addr = objectMapper.readValue(address, Object.class);
            doctor.setAddress(addr);
            doctor.setDate(new Date());

            Doctor saved = doctorRepository.save(doctor);
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("message", "Doctor added successfully");
            resp.put("doctor", saved);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure("Error adding doctor: " + e.getMessage());
        }
    }

    // Admin: GET all doctors
    @GetMapping("/api/admin/all-doctors")
    public Map<String, Object> allDoctors() {
        try {
            List<Doctor> doctors = doctorRepository.findAll();
            doctors.forEach(d -> d.setPassword(null));
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("doctors", doctors);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    // Admin: change doctor availability
    @PostMapping("/api/admin/change-avaliablity")
    public Map<String, Object> changeAvailability(@RequestBody Map<String, String> body) {
        try {
            String doctorId = body.get("doctorId");
            Optional<Doctor> docOpt = doctorRepository.findById(doctorId);
            if (docOpt.isEmpty()) return ApiResponse.failure("Doctor not found");
            Doctor d = docOpt.get();
            d.setAvailable(d.getAvailable() == null ? true : !d.getAvailable());
            doctorRepository.save(d);
            return ApiResponse.success("Doctor status changed successfully");
        } catch (Exception e) {
            return ApiResponse.failure(e.getMessage());
        }
    }

    @GetMapping("/api/doctor/list")
    public Map<String, Object> doctorList() {
        try {
            List<Doctor> doctors = doctorRepository.findAll();
            doctors.forEach(d -> {
                d.setEmail(null);
                d.setPassword(null);
            });
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("doctors", doctors);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/api/doctor/login")
    public Map<String, Object> loginDoctor(@RequestBody Map<String, String> body) {
        try {
            String email = body.get("email");
            String password = body.get("password");
            Optional<Doctor> docOpt = doctorRepository.findByEmail(email);
            if (docOpt.isEmpty()) return ApiResponse.failure("Doctor not found");
            Doctor d = docOpt.get();
            if (passwordEncoder.matches(password, d.getPassword())) {
                String token = jwtUtil.generateUserToken(d.getId());
                Map<String, Object> resp = ApiResponse.success("Login successful");
                resp.put("token", token);
                return resp;
            }
            return ApiResponse.failure("Invalid credentials");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @GetMapping("/api/doctor/appointments")
    public Map<String, Object> doctorAppointmentList(HttpServletRequest request) {
        try {
            String docId = (String) request.getAttribute("docId");
            List<Appointment> appoinments = appointmentRepository.findByDocId(docId);
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("appoinments", appoinments);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/api/doctor/complete-appointment")
    public Map<String, Object> appointmentComplete(HttpServletRequest request, @RequestBody Map<String, String> body) {
        try {
            String docId = (String) request.getAttribute("docId");
            String appointmentId = body.get("appointmentId");
            Optional<Appointment> apptOpt = appointmentRepository.findById(appointmentId);
            if (apptOpt.isPresent() && Objects.equals(apptOpt.get().getDocId(), docId)) {
                Appointment a = apptOpt.get();
                a.setIsCompleted(true);
                appointmentRepository.save(a);
                return ApiResponse.success("Appointment Completed");
            }
            return ApiResponse.failure("Mark Failed");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/api/doctor/cancel-appointment")
    public Map<String, Object> appointmentCancel(HttpServletRequest request, @RequestBody Map<String, String> body) {
        try {
            String docId = (String) request.getAttribute("docId");
            String appointmentId = body.get("appointmentId");
            Optional<Appointment> apptOpt = appointmentRepository.findById(appointmentId);
            if (apptOpt.isPresent() && Objects.equals(apptOpt.get().getDocId(), docId)) {
                Appointment a = apptOpt.get();
                a.setCancelled(true);
                appointmentRepository.save(a);
                return ApiResponse.success("Appointment Cancelled");
            }
            return ApiResponse.failure("Cancellation Failed");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @GetMapping("/api/doctor/dashboard")
    public Map<String, Object> doctorDashboard(HttpServletRequest request) {
        try {
            String docId = (String) request.getAttribute("docId");
            List<Appointment> appoinments = appointmentRepository.findByDocId(docId);
            double earnings = 0;
            Set<String> patients = new HashSet<>();
            for (Appointment a : appoinments) {
                boolean completed = Boolean.TRUE.equals(a.getIsCompleted());
                boolean paid = Boolean.TRUE.equals(a.getPayment());
                if (completed || paid) {
                    earnings += a.getAmount() == null ? 0 : a.getAmount().doubleValue();
                }
                if (a.getUserId() != null) patients.add(a.getUserId());
            }
            List<Appointment> latest = new ArrayList<>(appoinments);
            int from = Math.max(0, latest.size() - 5);
            latest = latest.subList(from, latest.size());
            Collections.reverse(latest);

            Map<String, Object> dashData = new LinkedHashMap<>();
            dashData.put("appoinments", appoinments.size());
            dashData.put("earnings", earnings);
            dashData.put("patients", patients.size());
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

    @GetMapping("/api/doctor/profile")
    public Map<String, Object> getProfile(HttpServletRequest request) {
        try {
            String docId = (String) request.getAttribute("docId");
            Optional<Doctor> docOpt = doctorRepository.findById(docId);
            if (docOpt.isEmpty()) return ApiResponse.failure("Doctor not found");
            Doctor d = docOpt.get();
            d.setPassword(null);
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("profiledata", d);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping(value = "/api/doctor/update-profile", consumes = {"multipart/form-data"})
    public Map<String, Object> updateProfile(
            HttpServletRequest request,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "speciality", required = false) String speciality,
            @RequestParam(value = "degree", required = false) String degree,
            @RequestParam(value = "experience", required = false) String experience,
            @RequestParam(value = "about", required = false) String about,
            @RequestParam(value = "fees", required = false) String fees,
            @RequestParam(value = "address", required = false) String address,
            @RequestParam(value = "available", required = false) String available,
            @RequestParam(value = "image", required = false) MultipartFile imageFile
    ) {
        try {
            String docId = (String) request.getAttribute("docId");
            Optional<Doctor> docOpt = doctorRepository.findById(docId);
            if (docOpt.isEmpty()) return ApiResponse.failure("Doctor not found");
            Doctor d = docOpt.get();
            if (name != null) d.setName(name);
            if (speciality != null) d.setSpeciality(speciality);
            if (degree != null) d.setDegree(degree);
            if (experience != null) d.setExperience(experience);
            if (about != null) d.setAbout(about);
            if (fees != null) d.setFees(Double.parseDouble(fees));
            if (address != null) {
                Object addr = objectMapper.readValue(address, Object.class);
                d.setAddress(addr);
            }
            if (available != null) d.setAvailable(Boolean.parseBoolean(available));
            if (imageFile != null && !imageFile.isEmpty()) {
                String imageUrl = cloudinaryService.uploadImage(imageFile);
                d.setImage(imageUrl);
            }
            doctorRepository.save(d);
            return ApiResponse.success("Profile updated successfully");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }
}
