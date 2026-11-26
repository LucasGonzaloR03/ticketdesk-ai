package com.ticketdesk.crypto;

public record Ciphertext(byte[] encrypted, byte[] iv) {
}
