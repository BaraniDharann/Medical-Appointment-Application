package com.medical.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Map;

@Service
public class CloudinaryService {

    @Autowired
    private Cloudinary cloudinary;

    public String uploadImage(MultipartFile file) throws IOException {
        File temp = File.createTempFile("upload-", "-" + file.getOriginalFilename());
        try {
            file.transferTo(temp);
            Map<?, ?> result = cloudinary.uploader().upload(temp, ObjectUtils.asMap("resource_type", "image"));
            return (String) result.get("secure_url");
        } finally {
            try { Files.deleteIfExists(temp.toPath()); } catch (IOException ignored) { }
        }
    }
}
