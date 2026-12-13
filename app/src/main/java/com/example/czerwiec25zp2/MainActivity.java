package com.example.czerwiec25zp2;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    private static final int ALPHABET_SIZE = 26;

    private EditText etEncryptionKey;
    private EditText etPlainText;
    private TextView tvEncryptedOutput;
    private TextView tvBruteForceResults;

    private final ActivityResultLauncher<String> createFileLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.CreateDocument("text/plain"),
                    this::writeCipherToUri
            );

    private final ActivityResultLauncher<String[]> openFileLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    this::readTextFromUri
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etEncryptionKey = findViewById(R.id.etEncryptionKey);
        etPlainText = findViewById(R.id.etPlainText);
        tvEncryptedOutput = findViewById(R.id.tvEncryptedOutput);
        tvBruteForceResults = findViewById(R.id.tvBruteForceResults);

        tvEncryptedOutput.setMovementMethod(new ScrollingMovementMethod());

        Button btnEncrypt = findViewById(R.id.btnEncrypt);
        Button btnDecrypt = findViewById(R.id.btnDecrypt);
        Button btnSaveCipherToFile = findViewById(R.id.btnSaveCipherToFile);
        Button btnLoadFromFile = findViewById(R.id.btnLoadFromFile);
        Button btnCopyCipher = findViewById(R.id.btnCopyCipher);
        Button btnBruteForce = findViewById(R.id.btnBruteForce);

        btnEncrypt.setOnClickListener(v -> performCipher(true));
        btnDecrypt.setOnClickListener(v -> performCipher(false));

        btnSaveCipherToFile.setOnClickListener(v -> {
            String encryptedText = tvEncryptedOutput.getText().toString();
            if (encryptedText.isEmpty()) {
                Toast.makeText(this, "Brak zaszyfrowanego tekstu do zapisania", Toast.LENGTH_SHORT).show();
                return;
            }
            createFileLauncher.launch("szyfr.txt");
        });

        btnLoadFromFile.setOnClickListener(v ->
                openFileLauncher.launch(new String[]{"text/plain", "text/*"})
        );

        btnCopyCipher.setOnClickListener(v -> copyCipherToClipboard());
        btnBruteForce.setOnClickListener(v -> showAllCaesarShifts());
    }

    private void performCipher(boolean encrypt) {
        int key = parseKeyOrDefault();
        int effectiveShift = encrypt ? key : -key;
        String inputText = etPlainText.getText().toString();
        String transformed = applyCaesarCipher(inputText, effectiveShift);
        tvEncryptedOutput.setText(transformed);
    }

    private int parseKeyOrDefault() {
        String rawKey = etEncryptionKey.getText().toString().trim();
        if (rawKey.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(rawKey);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String applyCaesarCipher(String text, int shift) {
        int normalizedShift = ((shift % ALPHABET_SIZE) + ALPHABET_SIZE) % ALPHABET_SIZE;
        StringBuilder result = new StringBuilder(text.length());

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch >= 'a' && ch <= 'z') {
                char shifted = (char) ('a' + (ch - 'a' + normalizedShift) % ALPHABET_SIZE);
                result.append(shifted);
            } else if (ch >= 'A' && ch <= 'Z') {
                char shifted = (char) ('A' + (ch - 'A' + normalizedShift) % ALPHABET_SIZE);
                result.append(shifted);
            } else {
                result.append(ch);
            }
        }
        return result.toString();
    }

    private void writeCipherToUri(Uri uri) {
        if (uri == null) {
            return;
        }
        String cipherText = tvEncryptedOutput.getText().toString();
        try (OutputStream outputStream = getContentResolver().openOutputStream(uri)) {
            if (outputStream != null) {
                outputStream.write(cipherText.getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this, "Zapisano szyfr w pliku", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, "Błąd podczas zapisu pliku", Toast.LENGTH_SHORT).show();
        }
    }

    private void readTextFromUri(Uri uri) {
        if (uri == null) {
            return;
        }
        StringBuilder content = new StringBuilder();
        try (InputStream inputStream = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (!firstLine) {
                    content.append('\n');
                }
                content.append(line);
                firstLine = false;
            }
            etPlainText.setText(content.toString());
            Toast.makeText(this, "Wczytano tekst z pliku", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(this, "Błąd podczas odczytu pliku", Toast.LENGTH_SHORT).show();
        }
    }

    private void copyCipherToClipboard() {
        String cipherText = tvEncryptedOutput.getText().toString();
        if (cipherText.isEmpty()) {
            Toast.makeText(this, "Brak tekstu do skopiowania", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText("Zaszyfrowany tekst", cipherText);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Skopiowano szyfr do schowka", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAllCaesarShifts() {
        String sourceText = tvEncryptedOutput.getText().toString();
        if (sourceText.isEmpty()) {
            sourceText = etPlainText.getText().toString();
        }
        if (sourceText.isEmpty()) {
            Toast.makeText(this, "Wpisz lub zaszyfruj tekst", Toast.LENGTH_SHORT).show();
            return;
        }

        String previewSample = sourceText.length() > 45
                ? sourceText.substring(0, 45) + "..."
                : sourceText;

        StringBuilder bruteForceBuilder = new StringBuilder("Wszystkie przesunięcia (Brute Force):\n");
        for (int key = 1; key < ALPHABET_SIZE; key++) {
            bruteForceBuilder.append("Klucz -")
                    .append(key)
                    .append(": ")
                    .append(applyCaesarCipher(previewSample, -key))
                    .append("\n");
        }
        tvBruteForceResults.setText(bruteForceBuilder.toString());
    }
}