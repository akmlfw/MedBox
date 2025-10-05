package com.akmlf.medbox;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    private EditText emailEditText, passwordEditText;
    private TextView registerTextView;  // Ubah menjadi TextView

    // Inisialisasi Realtime Database
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Inisialisasi elemen UI
        emailEditText = findViewById(R.id.email);
        passwordEditText = findViewById(R.id.password);
        registerTextView = findViewById(R.id.register_text);  // Ganti dengan ID TextView untuk register

        // Inisialisasi Firebase Realtime Database
        mDatabase = FirebaseDatabase.getInstance().getReference("users");

        // Menangani klik login button
        findViewById(R.id.login_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = emailEditText.getText().toString();
                String password = passwordEditText.getText().toString();

                // Validasi input
                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Email atau password kosong!", Toast.LENGTH_SHORT).show();
                } else {
                    // Melakukan pengecekan login di Firebase
                    mDatabase.orderByChild("email").equalTo(email).addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(DataSnapshot dataSnapshot) {
                            if (dataSnapshot.exists()) {
                                // User ditemukan, periksa password
                                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                                    String storedPassword = snapshot.child("password").getValue(String.class);
                                    if (storedPassword != null && storedPassword.equals(password)) {
                                        // Password cocok
                                        Toast.makeText(LoginActivity.this, "Login Berhasil!", Toast.LENGTH_SHORT).show();
                                        // Pindah ke MainActivity setelah login sukses
                                        startActivity(new Intent(LoginActivity.this, MainActivity.class));
                                        finish();  // Menutup LoginActivity agar pengguna tidak kembali ke halaman login
                                        return;
                                    }
                                }
                                // Jika password salah
                                Toast.makeText(LoginActivity.this, "Password salah!", Toast.LENGTH_SHORT).show();
                            } else {
                                // Jika email tidak ditemukan
                                Toast.makeText(LoginActivity.this, "Email tidak ditemukan!", Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onCancelled(DatabaseError databaseError) {
                            Toast.makeText(LoginActivity.this, "Terjadi kesalahan, coba lagi nanti.", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });

        // Menangani klik teks "Register" yang diganti dengan TextView
        registerTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Pindah ke RegisterActivity ketika teks register diklik
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            }
        });
    }
}
