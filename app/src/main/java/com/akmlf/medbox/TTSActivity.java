package com.akmlf.medbox;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class TTSActivity extends AppCompatActivity {

    private EditText kotak1, kotak2, kotak3, kotak4, kotak5, kotak6, reminder, saatnyaMinum, setelahMinum;
    private Button btnSimpan;
    private DatabaseReference dbRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tts);

        kotak1 = findViewById(R.id.kotak1);
        kotak2 = findViewById(R.id.kotak2);
        kotak3 = findViewById(R.id.kotak3);
        kotak4 = findViewById(R.id.kotak4);
        kotak5 = findViewById(R.id.kotak5);
        kotak6 = findViewById(R.id.kotak6);
        reminder = findViewById(R.id.reminder);
        saatnyaMinum = findViewById(R.id.saatnya_minum);
        setelahMinum = findViewById(R.id.setelah_minum);
        btnSimpan = findViewById(R.id.btn_simpan);

        // Referensi ke database Firebase
        dbRef = FirebaseDatabase.getInstance().getReference("tts");

        // Ambil data dari database dan tampilkan di input
        loadData();

        // Simpan data ke Firebase
        btnSimpan.setOnClickListener(v -> saveData());

        // Menu icon handler
        ImageView menuIcon = findViewById(R.id.menu_icon);
        menuIcon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PopupMenu popupMenu = new PopupMenu(TTSActivity.this, menuIcon);
                popupMenu.getMenuInflater().inflate(R.menu.menu_main, popupMenu.getMenu());

                popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                    @Override
                    public boolean onMenuItemClick(MenuItem item) {
                        int id = item.getItemId();
                        if (id == R.id.menu_atur_jadwal) {
                            // Buka halaman Atur Jadwal
                            Intent intent = new Intent(TTSActivity.this, AturJadwalActivity.class);
                            startActivity(intent);
                            return true;
                        } else if (id == R.id.menu_record_minum_obat) {
                            startActivity(new Intent(TTSActivity.this, RecordActivity.class));
                            return true;
                        } else if (id == R.id.menu_dashboard) {
                            // Buka halaman Dashboard (MainActivity)
                            Intent intent = new Intent(TTSActivity.this, MainActivity.class);
                            startActivity(intent);
                            return true;
                        } else if (id == R.id.menu_tts) {
                            // Buka halaman TTS (Text To Speech)
                            Intent intent = new Intent(TTSActivity.this, TTSActivity.class); // Make sure TTSActivity exists
                            startActivity(intent);
                            return true;
                        } else if (id == R.id.menu_logout) {
                            // Logout dan kembali ke login
                            Intent intent = new Intent(TTSActivity.this, LoginActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            return true;
                        }
                        return true;
                    }
                });

                popupMenu.show();
            }
        });
    }

    private void loadData() {
        dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    kotak1.setText(dataSnapshot.child("kotak1").getValue(String.class));
                    kotak2.setText(dataSnapshot.child("kotak2").getValue(String.class));
                    kotak3.setText(dataSnapshot.child("kotak3").getValue(String.class));
                    kotak4.setText(dataSnapshot.child("kotak4").getValue(String.class));
                    kotak5.setText(dataSnapshot.child("kotak5").getValue(String.class));
                    kotak6.setText(dataSnapshot.child("kotak6").getValue(String.class));
                    reminder.setText(dataSnapshot.child("reminder").getValue(String.class));
                    saatnyaMinum.setText(dataSnapshot.child("saatnya_minum").getValue(String.class));
                    setelahMinum.setText(dataSnapshot.child("setelah_minum").getValue(String.class));
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Toast.makeText(TTSActivity.this, "Error loading data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveData() {
        String textKotak1 = kotak1.getText().toString();
        String textKotak2 = kotak2.getText().toString();
        String textKotak3 = kotak3.getText().toString();
        String textKotak4 = kotak4.getText().toString();
        String textKotak5 = kotak5.getText().toString();
        String textKotak6 = kotak6.getText().toString();
        String textReminder = reminder.getText().toString();
        String textSaatnyaMinum = saatnyaMinum.getText().toString();
        String textSetelahMinum = setelahMinum.getText().toString();

        dbRef.child("kotak1").setValue(textKotak1);
        dbRef.child("kotak2").setValue(textKotak2);
        dbRef.child("kotak3").setValue(textKotak3);
        dbRef.child("kotak4").setValue(textKotak4);
        dbRef.child("kotak5").setValue(textKotak5);
        dbRef.child("kotak6").setValue(textKotak6);
        dbRef.child("reminder").setValue(textReminder);
        dbRef.child("saatnya_minum").setValue(textSaatnyaMinum);
        dbRef.child("setelah_minum").setValue(textSetelahMinum);

        Toast.makeText(TTSActivity.this, "Data berhasil disimpan", Toast.LENGTH_SHORT).show();
    }
}
