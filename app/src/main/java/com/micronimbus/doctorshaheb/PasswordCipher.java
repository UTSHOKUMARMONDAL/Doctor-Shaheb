package com.micronimbus.doctorshaheb;

public class PasswordCipher {

    public static String encrypt(String password) {
        if (password == null) return null;

        int len = password.length();
        int shift = (len <= 9) ? 8 : 9;
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < len; i++) {
            char ch = password.charAt(i);

            if (ch >= '0' && ch <= '9') {
                int digit = ch - '0';
                int shiftedDigit = (digit + 1) % 10;
                result.append(shiftedDigit);
            }
            else if (ch >= 'A' && ch <= 'Z') {
                char shiftedChar = (char) ('A' + (ch - 'A' + shift) % 26);
                result.append(shiftedChar);
            }
            else if (ch >= 'a' && ch <= 'z') {
                char shiftedChar = (char) ('a' + (ch - 'a' + shift) % 26);
                result.append(shiftedChar);
            }
            else {
                result.append(ch);
            }
        }
        return result.toString();
    }

    public static String decrypt(String encryptedPassword) {
        if (encryptedPassword == null) return null;

        int len = encryptedPassword.length();
        int shift = (len <= 9) ? 8 : 9;
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < len; i++) {
            char ch = encryptedPassword.charAt(i);

            if (ch >= '0' && ch <= '9') {
                int digit = ch - '0';
                int originalDigit = (digit - 1 + 10) % 10;
                result.append(originalDigit);
            }
            else if (ch >= 'A' && ch <= 'Z') {
                char originalChar = (char) ('A' + (ch - 'A' - shift + 26) % 26);
                result.append(originalChar);
            }
            else if (ch >= 'a' && ch <= 'z') {
                char originalChar = (char) ('a' + (ch - 'a' - shift + 26) % 26);
                result.append(originalChar);
            }
            else {
                result.append(ch);
            }
        }
        return result.toString();
    }
}