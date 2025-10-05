package com.akmlf.medbox;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AturJadwalActivity extends AppCompatActivity {

    private Spinner spinnerObat;
    private EditText jadwal1, jadwal2, jadwal3;
    private Button btnSimpan;
    private ListView listViewJadwal;
    private ImageButton menuIcon;

    private DatabaseReference dbRef;
    private List<JadwalModel> jadwalDataList;
    private JadwalAdapter jadwalAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_atur_jadwal);

        spinnerObat = findViewById(R.id.spinner_obat);
        jadwal1 = findViewById(R.id.jadwal1);
        jadwal2 = findViewById(R.id.jadwal2);
        jadwal3 = findViewById(R.id.jadwal3);
        btnSimpan = findViewById(R.id.btn_simpan);
        listViewJadwal = findViewById(R.id.list_jadwal);
        menuIcon = findViewById(R.id.menu_icon);

        DatabaseReference obatRef = FirebaseDatabase.getInstance().getReference("tts");
        List<String> obatList = new ArrayList<>();
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, obatList);
        spinnerObat.setAdapter(spinnerAdapter);

        for (int i = 1; i <= 6; i++) {
            final int index = i;
            obatRef.child("kotak" + index).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String namaObat = snapshot.getValue(String.class);
                    if (namaObat != null && !namaObat.isEmpty()) {
                        obatList.add(namaObat);
                        spinnerAdapter.notifyDataSetChanged();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(AturJadwalActivity.this, "Gagal mengambil data kotak" + index, Toast.LENGTH_SHORT).show();
                }
            });
        }

        dbRef = FirebaseDatabase.getInstance().getReference("aturjadwal");

        jadwalDataList = new ArrayList<>();
        jadwalAdapter = new JadwalAdapter(this, jadwalDataList);
        listViewJadwal.setAdapter(jadwalAdapter);

        jadwal1.setOnClickListener(v -> showTimePickerDialog(jadwal1));
        jadwal2.setOnClickListener(v -> showTimePickerDialog(jadwal2));
        jadwal3.setOnClickListener(v -> showTimePickerDialog(jadwal3));

        btnSimpan.setOnClickListener(view -> simpanData());

        tampilkanData();

        menuIcon.setOnClickListener(v -> showPopupMenu(v));
    }

    private void showPopupMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor, Gravity.START);
        popupMenu.getMenuInflater().inflate(R.menu.menu_main, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_atur_jadwal) {
                startActivity(new Intent(AturJadwalActivity.this, AturJadwalActivity.class));
                return true;
            } else if (id == R.id.menu_record_minum_obat) {
                startActivity(new Intent(AturJadwalActivity.this, RecordActivity.class));
                return true;
            } else if (id == R.id.menu_dashboard) {
                startActivity(new Intent(AturJadwalActivity.this, MainActivity.class));
                return true;
            } else if (id == R.id.menu_tts) {
                startActivity(new Intent(AturJadwalActivity.this, TTSActivity.class));
                return true;
            } else if (id == R.id.menu_logout) {
                Intent intent = new Intent(AturJadwalActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                return true;
            }
            return false;
        });

        popupMenu.show();
    }

    private void showTimePickerDialog(EditText editText) {
        int hour = 12;
        int minute = 0;

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                AturJadwalActivity.this,
                (view, hourOfDay, minuteOfHour) -> {
                    String time = String.format("%02d:%02d", hourOfDay, minuteOfHour);
                    editText.setText(time);
                },
                hour, minute, true
        );
        timePickerDialog.show();
    }

    private void simpanData() {
        String namaObat = spinnerObat.getSelectedItem().toString();
        String waktu1 = jadwal1.getText().toString();
        String waktu2 = jadwal2.getText().toString();
        String waktu3 = jadwal3.getText().toString();

        Jadwal jadwal = new Jadwal(namaObat, waktu1, waktu2, waktu3);

        dbRef.child(namaObat).setValue(jadwal)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        DatabaseReference waktuMinumRef = FirebaseDatabase.getInstance().getReference("waktuminum");
                        Map<String, String> waktuKosong = new HashMap<>();
                        waktuKosong.put("obat", namaObat);

                        if (!waktu1.isEmpty()) {
                            waktuKosong.put("waktu1", "");
                            waktuKosong.put("ket1", "0");
                            waktuKosong.put("push1", "");
                        }
                        if (!waktu2.isEmpty()) {
                            waktuKosong.put("waktu2", "");
                            waktuKosong.put("ket2", "0");
                            waktuKosong.put("push2", "");
                        }
                        if (!waktu3.isEmpty()) {
                            waktuKosong.put("waktu3", "");
                            waktuKosong.put("ket3", "0");
                            waktuKosong.put("push3", "");
                        }

                        waktuMinumRef.child(namaObat).setValue(waktuKosong);

                        Toast.makeText(AturJadwalActivity.this, "Data berhasil disimpan", Toast.LENGTH_SHORT).show();
                        jadwal1.setText("");
                        jadwal2.setText("");
                        jadwal3.setText("");
                    } else {
                        Toast.makeText(AturJadwalActivity.this, "Gagal menyimpan data", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void tampilkanData() {
        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                jadwalDataList.clear();

                if (!snapshot.exists()) {
                    jadwalAdapter.notifyDataSetChanged();
                    return;
                }

                for (DataSnapshot data : snapshot.getChildren()) {
                    String namaObat = data.getKey();
                    String j1 = data.child("jadwal1").getValue(String.class);
                    String j2 = data.child("jadwal2").getValue(String.class);
                    String j3 = data.child("jadwal3").getValue(String.class);

                    String gabung = "";
                    if (j1 != null && !j1.isEmpty()) gabung += j1;
                    if (j2 != null && !j2.isEmpty()) gabung += " ; " + j2;
                    if (j3 != null && !j3.isEmpty()) gabung += " ; " + j3;

                    jadwalDataList.add(new JadwalModel(namaObat, gabung));
                }

                jadwalAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AturJadwalActivity.this, "Gagal mengambil data.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    public static class Jadwal {
        String obat, jadwal1, jadwal2, jadwal3;

        public Jadwal() {
        }

        public Jadwal(String obat, String jadwal1, String jadwal2, String jadwal3) {
            this.obat = obat;
            this.jadwal1 = jadwal1;
            this.jadwal2 = jadwal2;
            this.jadwal3 = jadwal3;
        }

        public String getObat() {
            return obat;
        }

        public void setObat(String obat) {
            this.obat = obat;
        }

        public String getJadwal1() {
            return jadwal1;
        }

        public void setJadwal1(String jadwal1) {
            this.jadwal1 = jadwal1;
        }

        public String getJadwal2() {
            return jadwal2;
        }

        public void setJadwal2(String jadwal2) {
            this.jadwal2 = jadwal2;
        }

        public String getJadwal3() {
            return jadwal3;
        }

        public void setJadwal3(String jadwal3) {
            this.jadwal3 = jadwal3;
        }
    }
}
