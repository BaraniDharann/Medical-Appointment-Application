package com.medical.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "doctors")
public class Doctor {

    @Id
    @JsonProperty("_id")
    private String id;

    private String name;

    @Indexed(unique = true)
    private String email;

    private String password;

    @Field("Image")
    @JsonProperty("Image")
    private String image;

    private String speciality;

    private String degree;

    private String experience;

    private String about;

    private Boolean available = true;

    private Number fees;

    private Object address;

    private Date date = new Date();

    @Field("slots_booked")
    @JsonProperty("slots_booked")
    private Map<String, List<String>> slotsBooked = new HashMap<>();

    public Doctor() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public String getSpeciality() { return speciality; }
    public void setSpeciality(String speciality) { this.speciality = speciality; }

    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }

    public String getExperience() { return experience; }
    public void setExperience(String experience) { this.experience = experience; }

    public String getAbout() { return about; }
    public void setAbout(String about) { this.about = about; }

    public Boolean getAvailable() { return available; }
    public void setAvailable(Boolean available) { this.available = available; }

    public Number getFees() { return fees; }
    public void setFees(Number fees) { this.fees = fees; }

    public Object getAddress() { return address; }
    public void setAddress(Object address) { this.address = address; }

    public Date getDate() { return date; }
    public void setDate(Date date) { this.date = date; }

    public Map<String, List<String>> getSlotsBooked() { return slotsBooked; }
    public void setSlotsBooked(Map<String, List<String>> slotsBooked) { this.slotsBooked = slotsBooked; }
}
