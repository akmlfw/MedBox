package com.akmlf.medbox;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class RegisterActivity extends AppCompatActivity {

    private EditText emailEditText, passwordEditText, retypePasswordEditText;
    private Button registerButton;
    private TextView backToLoginTextView;

    // Inisialisasi Realtime Database
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Inisialisasi elemen UI
        emailEditText = findViewById(R.id.email);  // Ubah ID menjadi email
        passwordEditText = findViewById(R.id.password);
        retypePasswordEditText = findViewById(R.id.retype_password);  // ID untuk retype password
        registerButton = findViewById(R.id.register_button);
        backToLoginTextView = findViewById(R.id.back_to_login);

        // Inisialisasi Firebase Realtime Database
        mDatabase = FirebaseDatabase.getInstance().getReference("users");

        // Menangani klik tombol register
            registerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = emailEditText.getText().toString();
                String password = passwordEditText.getText().toString();
                String retypePassword = retypePasswordEditText.getText().toString();  // Ambil nilai retype password

                // Validasi input
                if (email.isEmpty() || password.isEmpty() || retypePassword.isEmpty()) {
                    Toast.makeText(RegisterActivity.this, "Email atau password tidak boleh kosong!", Toast.LENGTH_SHORT).show();
                } else if (!password.equals(retypePassword)) {
                    Toast.makeText(RegisterActivity.this, "Password dan retype password tidak cocok!", Toast.LENGTH_SHORT).show();
                } else {
                    // Membuat ID untuk pengguna baru
                    String userId = mDatabase.push().getKey();

                    // Membuat objek User untuk menyimpan data
                    User newUser = new User(email, password);

                    // Menyimpan data pengguna ke Firebase Realtime Database
                    if (userId != null) {
                        mDatabase.child(userId).setValue(newUser).addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(RegisterActivity.this, "Registrasi Berhasil!", Toast.LENGTH_SHORT).show();
                                // Kembali ke LoginActivity setelah registrasi berhasil
                                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                                startActivity(intent);
                                finish();  // Menutup RegisterActivity agar pengguna tidak kembali ke halaman ini
                            } else {
                                Toast.makeText(RegisterActivity.this, "Registrasi Gagal!", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }
            }
        });

        // Menangani klik teks "Back to Login"
        backToLoginTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Kembali ke LoginActivity tanpa registrasi
                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                startActivity(intent);
                finish();  // Menutup RegisterActivity
            }
        });
    }

    // Model untuk pengguna (User)
    public static class User {
        public String email;
        public String password;

        public User(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }
}
