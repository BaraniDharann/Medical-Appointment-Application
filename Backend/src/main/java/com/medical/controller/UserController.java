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
import com.medical.util.ValidationUtil;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import jakarta.servlet.http.HttpServletRequest;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired private UserRepository userRepository;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private CloudinaryService cloudinaryService;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private RazorpayClient razorpayClient;

    @Value("${razorpay.currency}")
    private String currency;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> body) {
        try {
            String name = body.get("name");
            String email = body.get("email");
            String password = body.get("password");

            if (name == null || email == null || password == null) {
                return ApiResponse.failure("Please fill all the fields");
            }
            if (!ValidationUtil.isEmail(email)) {
                return ApiResponse.failure("Invalid email format");
            }
            if (!ValidationUtil.isStrongPassword(password)) {
                return ApiResponse.failure("Password is not strong enough. It should be at least 8 characters long and include uppercase letters, lowercase letters, numbers, and symbols.");
            }

            if (userRepository.findByEmail(email).isPresent()) {
                return ApiResponse.failure("User with this email already exists");
            }

            String hashed = passwordEncoder.encode(password);
            User user = new User();
            user.setName(name);
            user.setEmail(email);
            user.setPassword(hashed);
            User saved = userRepository.save(user);

            String token = jwtUtil.generateUserToken(saved.getId());
            Map<String, Object> resp = ApiResponse.success("User registered successfully");
            resp.put("token", token);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        try {
            String email = body.get("email");
            String password = body.get("password");
            if (email == null || password == null) {
                return ApiResponse.failure("Please fill all the fields");
            }
            if (!ValidationUtil.isEmail(email)) {
                return ApiResponse.failure("Invalid email format");
            }
            Optional<User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isEmpty()) return ApiResponse.failure("User not found");
            User user = userOpt.get();
            if (!passwordEncoder.matches(password, user.getPassword())) {
                return ApiResponse.failure("Invalid credentials");
            }
            String token = jwtUtil.generateUserToken(user.getId());
            Map<String, Object> resp = ApiResponse.success("Login successful");
            resp.put("token", token);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @GetMapping("/getprofile")
    public Map<String, Object> getProfile(HttpServletRequest request) {
        try {
            String userId = (String) request.getAttribute("userId");
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) return ApiResponse.failure("User not found");
            User u = userOpt.get();
            u.setPassword(null);
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("user", u);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping(value = "/update-profile", consumes = {"multipart/form-data"})
    public Map<String, Object> updateProfile(
            HttpServletRequest request,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "address", required = false) String address,
            @RequestParam(value = "dob", required = false) String dob,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "Image", required = false) MultipartFile imageFile
    ) {
        try {
            String userId = (String) request.getAttribute("userId");
            if (name == null || phone == null || address == null || dob == null || gender == null) {
                return ApiResponse.failure("Please fill all the fields");
            }
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) return ApiResponse.failure("User not found");
            User u = userOpt.get();
            u.setName(name);
            u.setPhone(phone);
            u.setDob(dob);
            u.setGender(gender);
            Object addr = objectMapper.readValue(address, Object.class);
            u.setAddress(addr);
            if (imageFile != null && !imageFile.isEmpty()) {
                u.setImage(cloudinaryService.uploadImage(imageFile));
            }
            userRepository.save(u);
            return ApiResponse.success("Profile updated successfully");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/bookappoinment")
    public Map<String, Object> bookAppointment(HttpServletRequest request, @RequestBody Map<String, String> body) {
        try {
            String userId = (String) request.getAttribute("userId");
            String docId = body.get("docId");
            String slotDate = body.get("slotdate");
            String slotTime = body.get("slottime");

            Optional<Doctor> docOpt = doctorRepository.findById(docId);
            if (docOpt.isEmpty()) return ApiResponse.failure("Doctor not found");
            Doctor doc = docOpt.get();
            if (!Boolean.TRUE.equals(doc.getAvailable())) {
                return ApiResponse.failure("Doctor is not available");
            }

            Map<String, List<String>> slotsBooked = doc.getSlotsBooked();
            if (slotsBooked == null) slotsBooked = new HashMap<>();
            if (slotsBooked.containsKey(slotDate)) {
                if (slotsBooked.get(slotDate).contains(slotTime)) {
                    return ApiResponse.failure("Slot is not available");
                } else {
                    slotsBooked.get(slotDate).add(slotTime);
                }
            } else {
                List<String> times = new ArrayList<>();
                times.add(slotTime);
                slotsBooked.put(slotDate, times);
            }

            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) return ApiResponse.failure("User not found");
            User user = userOpt.get();
            user.setPassword(null);

            Map<String, Object> userData = objectMapper.convertValue(user, new TypeReference<>() {});
            Map<String, Object> docData = objectMapper.convertValue(doc, new TypeReference<>() {});
            docData.remove("slotsBooked");
            docData.remove("slots_booked");

            Appointment appointment = new Appointment();
            appointment.setUserId(userId);
            appointment.setDocId(docId);
            appointment.setUserData(userData);
            appointment.setDocData(docData);
            appointment.setAmount(doc.getFees());
            appointment.setSlotTime(slotTime);
            appointment.setSlotDate(slotDate);
            appointment.setDate(System.currentTimeMillis());

            Appointment saved = appointmentRepository.save(appointment);

            doc.setSlotsBooked(slotsBooked);
            doctorRepository.save(doc);

            Map<String, Object> resp = ApiResponse.success("Appointment booked successfully");
            resp.put("newAppointment", saved);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @GetMapping("/appoinments")
    public Map<String, Object> listAppointments(HttpServletRequest request) {
        try {
            String userId = (String) request.getAttribute("userId");
            List<Appointment> appointments = appointmentRepository.findByUserId(userId);
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("appointments", appointments);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/cancelappoinment")
    public Map<String, Object> cancelAppointment(HttpServletRequest request, @RequestBody Map<String, String> body) {
        try {
            String userId = (String) request.getAttribute("userId");
            String appoinmentId = body.get("appoinmentId");

            Optional<Appointment> apptOpt = appointmentRepository.findById(appoinmentId);
            if (apptOpt.isEmpty()) return ApiResponse.failure("Appointment not found");
            Appointment a = apptOpt.get();
            if (!Objects.equals(a.getUserId(), userId)) {
                return ApiResponse.failure("You are not authorized to cancel this appointment");
            }
            a.setCancelled(true);
            appointmentRepository.save(a);

            Optional<Doctor> docOpt = doctorRepository.findById(a.getDocId());
            if (docOpt.isPresent()) {
                Doctor d = docOpt.get();
                Map<String, List<String>> slotsBooked = d.getSlotsBooked();
                if (slotsBooked != null && slotsBooked.get(a.getSlotDate()) != null) {
                    List<String> filtered = new ArrayList<>(slotsBooked.get(a.getSlotDate()));
                    filtered.removeIf(t -> t.equals(a.getSlotTime()));
                    slotsBooked.put(a.getSlotDate(), filtered);
                    d.setSlotsBooked(slotsBooked);
                    doctorRepository.save(d);
                }
            }
            return ApiResponse.success("Appointment cancelled successfully");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/razorpayment")
    public Map<String, Object> razorpayment(@RequestBody Map<String, String> body) {
        try {
            String appoinmentId = body.get("appoinmentId");
            Optional<Appointment> apptOpt = appointmentRepository.findById(appoinmentId);
            if (apptOpt.isEmpty() || Boolean.TRUE.equals(apptOpt.get().getCancelled())) {
                return ApiResponse.failure("Appointment not found");
            }
            Appointment a = apptOpt.get();

            JSONObject options = new JSONObject();
            options.put("amount", a.getAmount().intValue() * 100);
            options.put("currency", currency);
            options.put("receipt", a.getId());

            Order order = razorpayClient.orders.create(options);
            Map<String, Object> orderMap = objectMapper.readValue(order.toString(), new TypeReference<>() {});
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("success", true);
            resp.put("order", orderMap);
            return resp;
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }

    @PostMapping("/verifypayment")
    public Map<String, Object> verifyRazorpay(@RequestBody Map<String, String> body) {
        try {
            String orderId = body.get("razorpay_order_id");
            Order orderInfo = razorpayClient.orders.fetch(orderId);
            String status = orderInfo.get("status");
            if ("paid".equals(status)) {
                String receipt = orderInfo.get("receipt");
                Optional<Appointment> apptOpt = appointmentRepository.findById(receipt);
                if (apptOpt.isPresent()) {
                    Appointment a = apptOpt.get();
                    a.setPayment(true);
                    appointmentRepository.save(a);
                }
                return ApiResponse.success("Payment successful");
            }
            return ApiResponse.failure("Payment failed");
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.failure(e.getMessage());
        }
    }
}
