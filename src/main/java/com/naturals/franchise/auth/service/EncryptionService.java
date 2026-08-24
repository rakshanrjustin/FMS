package com.naturals.franchise.auth.service;

public interface EncryptionService {

    String encrypt(String plaintext);

    String decrypt(String ciphertext);
}
