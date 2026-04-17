package com.medical.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;

@Document(collection = "appointments")
public class Appointment {

    @Id
    @JsonProperty("_id")
    private String id;

    private String userId;

    private String docId;

    private String slotDate;

    private String slotTime;

    private Map<String, Object> userData;

    private Map<String, Object> docData;

    private Number amount;

    private Long date;

    private Boolean cancelled = false;

    private Boolean payment = false;

    private Boolean isCompleted = false;

    public Appointment() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getDocId() { return docId; }
    public void setDocId(String docId) { this.docId = docId; }

    public String getSlotDate() { return slotDate; }
    public void setSlotDate(String slotDate) { this.slotDate = slotDate; }

    public String getSlotTime() { return slotTime; }
    public void setSlotTime(String slotTime) { this.slotTime = slotTime; }

    public Map<String, Object> getUserData() { return userData; }
    public void setUserData(Map<String, Object> userData) { this.userData = userData; }

    public Map<String, Object> getDocData() { return docData; }
    public void setDocData(Map<String, Object> docData) { this.docData = docData; }

    public Number getAmount() { return amount; }
    public void setAmount(Number amount) { this.amount = amount; }

    public Long getDate() { return date; }
    public void setDate(Long date) { this.date = date; }

    public Boolean getCancelled() { return cancelled; }
    public void setCancelled(Boolean cancelled) { this.cancelled = cancelled; }

    public Boolean getPayment() { return payment; }
    public void setPayment(Boolean payment) { this.payment = payment; }

    public Boolean getIsCompleted() { return isCompleted; }
    public void setIsCompleted(Boolean completed) { isCompleted = completed; }
}
