package com.github.yildizmy.util;

import lombok.experimental.UtilityClass;

import java.util.regex.Pattern;

@UtilityClass
public class SensitiveInfoDetector {

    private static final Pattern ID_CARD_PATTERN = Pattern.compile(
            "[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "1[3-9]\\d{9}"
    );

    private static final Pattern BANK_CARD_PATTERN = Pattern.compile(
            "\\d{16,19}"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"
    );

    private static final Pattern PASSPORT_PATTERN = Pattern.compile(
            "[A-Z]\\d{8}|[A-Z]{2}\\d{7}|E\\d{8}"
    );

    public boolean containsSensitiveInfo(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        return ID_CARD_PATTERN.matcher(text).find()
                || PHONE_PATTERN.matcher(text).find()
                || BANK_CARD_PATTERN.matcher(text).find()
                || EMAIL_PATTERN.matcher(text).find()
                || PASSPORT_PATTERN.matcher(text).find();
    }

    public String mask(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String masked = text;
        masked = ID_CARD_PATTERN.matcher(masked).replaceAll(mr -> maskIdCard(mr.group()));
        masked = PHONE_PATTERN.matcher(masked).replaceAll(mr -> maskPhone(mr.group()));
        masked = BANK_CARD_PATTERN.matcher(masked).replaceAll(mr -> maskBankCard(mr.group()));
        masked = EMAIL_PATTERN.matcher(masked).replaceAll(mr -> maskEmail(mr.group()));
        masked = PASSPORT_PATTERN.matcher(masked).replaceAll(mr -> maskPassport(mr.group()));
        return masked;
    }

    private String maskIdCard(String idCard) {
        if (idCard.length() < 8) {
            return idCard;
        }
        return idCard.substring(0, 6) + "********" + idCard.substring(idCard.length() - 4);
    }

    private String maskPhone(String phone) {
        if (phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private String maskBankCard(String bankCard) {
        if (bankCard.length() < 8) {
            return bankCard;
        }
        return bankCard.substring(0, 4) + "****" + bankCard.substring(bankCard.length() - 4);
    }

    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return email;
        }
        String username = email.substring(0, atIndex);
        String domain = email.substring(atIndex);
        if (username.length() <= 2) {
            return username.charAt(0) + "*" + domain;
        }
        return username.charAt(0) + "***" + username.charAt(username.length() - 1) + domain;
    }

    private String maskPassport(String passport) {
        if (passport.length() < 5) {
            return passport;
        }
        return passport.substring(0, 2) + "****" + passport.substring(passport.length() - 2);
    }
}
