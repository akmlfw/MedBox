package com.akmlf.medbox;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class RecordActivity extends AppCompatActivity {

    private ListView listView;
    private RecordAdapter adapter;
    private List<RecordModel> recordList;
    private DatabaseReference dbRef;
    private ImageButton menuIcon; // Variabel untuk tombol menu

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_record);

        // Inisialisasi semua view
        listView = findViewById(R.id.listview_records);
        menuIcon = findViewById(R.id.menu_icon); // Inisialisasi tombol menu
        recordList = new ArrayList<>();
        adapter = new RecordAdapter(this, recordList);
        listView.setAdapter(adapter);

        // Set listener untuk tombol menu
        menuIcon.setOnClickListener(this::showPopupMenu);

        // Ambil data dari Firebase
        dbRef = FirebaseDatabase.getInstance().getReference("waktuminum_record");
        fetchData();
    }

    private void fetchData() {
        dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                recordList.clear();
                TreeMap<String, DataSnapshot> sortedDates = new TreeMap<>();
                for (DataSnapshot dateSnapshot : dataSnapshot.getChildren()) {
                    sortedDates.put(dateSnapshot.getKey(), dateSnapshot);
                }

                for (DataSnapshot dateSnapshot : sortedDates.values()) {
                    String tanggal = dateSnapshot.getKey();
                    for (DataSnapshot drugSnapshot : dateSnapshot.getChildren()) {
                        String namaObat = drugSnapshot.getKey();

                        Map<String, String> dataMap = new HashMap<>();
                        for(DataSnapshot detailSnapshot : drugSnapshot.getChildren()){
                            dataMap.put(detailSnapshot.getKey(), detailSnapshot.getValue().toString());
                        }

                        for(int i = 1; i <= 3; i++){
                            String waktuKey = "waktu" + i;
                            String ketKey = "ket" + i;

                            if(dataMap.containsKey(waktuKey) && !dataMap.get(waktuKey).isEmpty()){
                                String waktuMinum = dataMap.get(waktuKey);
                                String ketValue = dataMap.get(ketKey);
                                String status = convertKetToString(ketValue);
                                recordList.add(new RecordModel(tanggal, namaObat, waktuMinum, status));
                            }
                        }
                    }
                }
                Collections.reverse(recordList);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(RecordActivity.this, "Gagal memuat data.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String convertKetToString(String ket) {
        if (ket == null) return "N/A";
        switch (ket) {
            case "1": return "Tepat Waktu";
            case "2": return "Agak Terlambat";
            case "3": return "Terlambat";
            default: return "Belum Diminum";
        }
    }

    // Fungsi untuk menampilkan menu (sama seperti di MainActivity)
    private void showPopupMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor, Gravity.START);
        popupMenu.getMenuInflater().inflate(R.menu.menu_main, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_dashboard) {
                startActivity(new Intent(RecordActivity.this, MainActivity.class));
                return true;
            } else if (id == R.id.menu_record_minum_obat) {
                // Sudah di halaman ini, tidak perlu aksi
                return true;
            } else if (id == R.id.menu_atur_jadwal) {
                startActivity(new Intent(RecordActivity.this, AturJadwalActivity.class));
                return true;
            } else if (id == R.id.menu_tts) {
                startActivity(new Intent(RecordActivity.this, TTSActivity.class));
                return true;
            } else if (id == R.id.menu_logout) {
                Intent intent = new Intent(RecordActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                return true;
            }
            return false;
        });

        popupMenu.show();
    }
}