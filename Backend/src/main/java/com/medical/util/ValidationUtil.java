package com.medical.util;

import org.apache.commons.validator.routines.EmailValidator;

import java.util.regex.Pattern;

public final class ValidationUtil {

    private ValidationUtil() {}

    public static boolean isEmail(String email) {
        return email != null && EmailValidator.getInstance().isValid(email);
    }

    // Mirrors validator.isStrongPassword default: minLength=8, 1 lowercase, 1 uppercase, 1 number, 1 symbol
    private static final Pattern STRONG = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$"
    );

    public static boolean isStrongPassword(String pwd) {
        return pwd != null && STRONG.matcher(pwd).matches();
    }
}
