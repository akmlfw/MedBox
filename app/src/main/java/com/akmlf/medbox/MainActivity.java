package com.akmlf.medbox;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.util.Collections;
import java.util.Comparator;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.CombinedData;
import com.github.mikephil.charting.data.ScatterData;
import com.github.mikephil.charting.data.ScatterDataSet;
import com.github.mikephil.charting.charts.ScatterChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class MainActivity extends AppCompatActivity {

    private ImageButton menuIcon;
    private DatabaseReference mDatabase;
    private LineChart lineChart1, lineChart2, lineChart3, lineChart4, lineChart5, lineChart6;

    // Variabel untuk menyimpan data skor dan tanggal untuk popup
    private Map<String, ArrayList<String>> medicationDateLabelsMap = new HashMap<>();
    private Map<String, Map<String, String>> medicationStatusMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        menuIcon = findViewById(R.id.menu_icon);

        // Firebase reference
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // Cek periodik
        setUpPeriodicCheck();

        // Notification Channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "medication_channel",
                    "Medication Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Notifications for medication check");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        // Tombol menu
        menuIcon.setOnClickListener(this::showPopupMenu);

        processCumulativeMedicationData(); // Panggil fungsi perhitungan

        // Inisialisasi dan panggil data untuk grafik
        lineChart1 = findViewById(R.id.lineChart1);
        lineChart2 = findViewById(R.id.lineChart2);
        lineChart3 = findViewById(R.id.lineChart3);
        lineChart4 = findViewById(R.id.lineChart4);
        lineChart5 = findViewById(R.id.lineChart5);
        lineChart6 = findViewById(R.id.lineChart6);
        grafikMedicationData();
        checkAndRequestNotificationPermission();
    }

    private void checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Izin notifikasi diberikan.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Izin notifikasi ditolak.", Toast.LENGTH_LONG).show();
            }
        }
    }

    /**
     * FUNGSI BARU (KUMULATIF)
     * Fungsi ini menggantikan processMedicationData untuk menghitung skor secara kumulatif.
     */
    private void processCumulativeMedicationData() {
        // Tag untuk Logcat agar mudah difilter
        final String TAG = "NaiveBayesProses";

        DatabaseReference aturJadwalRef = mDatabase.child("aturjadwal");
        DatabaseReference waktuMinumRecordRef = mDatabase.child("waktuminum_record");

        Log.d(TAG, "===== PROSES PERHITUNGAN SKOR DIMULAI =====");

        // LANGKAH 1: Ambil daftar SEMUA obat yang terdaftar di 'aturjadwal'
        Log.d(TAG, "[LANGKAH 1] Mengambil daftar semua obat dari 'aturjadwal'...");
        aturJadwalRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot aturJadwalSnapshot) {
                Set<String> allScheduledDrugs = new HashSet<>();
                for (DataSnapshot drugSnapshot : aturJadwalSnapshot.getChildren()) {
                    allScheduledDrugs.add(drugSnapshot.getKey());
                }

                if (allScheduledDrugs.isEmpty()) {
                    Log.w(TAG, "[LANGKAH 1] Gagal: Tidak ada obat yang dijadwalkan di 'aturjadwal'. Proses dihentikan.");
                    return;
                }
                Log.d(TAG, "[LANGKAH 1] SUKSES: Ditemukan " + allScheduledDrugs.size() + " obat terjadwal: " + allScheduledDrugs.toString());

                // LANGKAH 2: Setelah daftar obat didapat, lanjutkan membaca 'waktuminum_record'
                Log.d(TAG, "\n[LANGKAH 2] Mengambil data riwayat minum obat dari 'waktuminum_record'...");
                waktuMinumRecordRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot recordSnapshot) {
                        Log.d(TAG, "[LANGKAH 2] SUKSES: Data 'waktuminum_record' berhasil diambil.");

                        // Urutkan data berdasarkan tanggal (kunci)
                        TreeMap<String, DataSnapshot> sortedDates = new TreeMap<>();
                        for (DataSnapshot dateSnapshot : recordSnapshot.getChildren()) {
                            sortedDates.put(dateSnapshot.getKey(), dateSnapshot);
                        }
                        Log.d(TAG, "Data diurutkan berdasarkan tanggal. Total " + sortedDates.size() + " hari data ditemukan.");

                        // Variabel untuk menyimpan total kumulatif
                        int cumulativeTotk1 = 0, cumulativeTotk2 = 0, cumulativeTotk3 = 0;
                        // Variabel untuk menyimpan data kumulatif per obat
                        Map<String, int[]> cumulativePerObatData = new HashMap<>();

                        // Looping untuk setiap tanggal yang ada di record
                        for (Map.Entry<String, DataSnapshot> dateEntry : sortedDates.entrySet()) {
                            String currentDate = dateEntry.getKey();
                            DataSnapshot dailyDataSnapshot = dateEntry.getValue();
                            Log.d(TAG, "\n--- Memproses Tanggal: " + currentDate + " ---");

                            // Akumulasi data dari hari saat ini
                            for (DataSnapshot obatSnapshot : dailyDataSnapshot.getChildren()) {
                                String obatName = obatSnapshot.getKey();
                                // Siapkan map jika obat ini baru pertama kali muncul
                                if (!cumulativePerObatData.containsKey(obatName)) {
                                    cumulativePerObatData.put(obatName, new int[3]);
                                }
                                for (DataSnapshot ketSnapshot : obatSnapshot.getChildren()) {
                                    if (ketSnapshot.getKey().startsWith("ket")) {
                                        int value = Integer.parseInt(ketSnapshot.getValue().toString());
                                        if (value == 1) { // Tepat Waktu
                                            cumulativeTotk1++;
                                            cumulativePerObatData.get(obatName)[0]++;
                                        } else if (value == 2) { // Agak Terlambat
                                            cumulativeTotk2++;
                                            cumulativePerObatData.get(obatName)[1]++;
                                        } else if (value == 3) { // Terlambat
                                            cumulativeTotk3++;
                                            cumulativePerObatData.get(obatName)[2]++;
                                        }
                                    }
                                }
                            }

                            Log.d(TAG, "Total Kumulatif s/d " + currentDate + ": TepatWaktu(k1)=" + cumulativeTotk1 + ", AgakTerlambat(k2)=" + cumulativeTotk2 + ", Terlambat(k3)=" + cumulativeTotk3);
                            int totalKetCumulative = cumulativeTotk1 + cumulativeTotk2 + cumulativeTotk3;
                            Log.d(TAG, "Total Semua Keterangan Kumulatif: " + totalKetCumulative);

                            // LANGKAH 3: Hitung skor untuk SEMUA obat yang dijadwalkan pada tanggal saat ini
                            Log.d(TAG, "[LANGKAH 3] Menghitung skor Naive Bayes untuk semua obat terjadwal pada tanggal " + currentDate);
                            for (String obat : allScheduledDrugs) {
                                Log.d(TAG, "--> Menghitung untuk Obat: '" + obat + "'");
                                int perobat1 = 0, perobat2 = 0, perobat3 = 0;

                                // Ambil data kumulatif untuk obat ini
                                if (cumulativePerObatData.containsKey(obat)) {
                                    int[] perObatCounts = cumulativePerObatData.get(obat);
                                    perobat1 = perObatCounts[0];
                                    perobat2 = perObatCounts[1];
                                    perobat3 = perObatCounts[2];
                                }
                                Log.d(TAG, "    Data Kumulatif Obat '" + obat + "': k1=" + perobat1 + ", k2=" + perobat2 + ", k3=" + perobat3);

                                // Hitung Probabilitas Prior P(k)
                                double pp1 = (totalKetCumulative != 0) ? (double) cumulativeTotk1 / totalKetCumulative : 0; // P(Tepat Waktu)
                                double pp2 = (totalKetCumulative != 0) ? (double) cumulativeTotk2 / totalKetCumulative : 0; // P(Agak Terlambat)
                                double pp3 = (totalKetCumulative != 0) ? (double) cumulativeTotk3 / totalKetCumulative : 0; // P(Terlambat)
                                Log.d(TAG, String.format(Locale.US, "    Prob. Prior: P(k1)=%.3f, P(k2)=%.3f, P(k3)=%.3f", pp1, pp2, pp3));

                                // Hitung Likelihood P(Obat | k)
                                double ppl1 = (cumulativeTotk1 == 0) ? 0 : (double) perobat1 / cumulativeTotk1; // P(Obat | Tepat Waktu)
                                double ppl2 = (cumulativeTotk2 == 0) ? 0 : (double) perobat2 / cumulativeTotk2; // P(Obat | Agak Terlambat)
                                double ppl3 = (cumulativeTotk3 == 0) ? 0 : (double) perobat3 / cumulativeTotk3; // P(Obat | Terlambat)
                                Log.d(TAG, String.format(Locale.US, "    Likelihood: P('%s'|k1)=%.3f, P('%s'|k2)=%.3f, P('%s'|k3)=%.3f", obat, ppl1, obat, ppl2, obat, ppl3));

                                // Hitung Probabilitas Posterior P(k) * P(Obat | k)
                                double ppp1 = pp1 * ppl1;
                                double ppp2 = pp2 * ppl2;
                                double ppp3 = pp3 * ppl3;
                                Log.d(TAG, String.format(Locale.US, "    Prob. Posterior: V(k1)=%.3f, V(k2)=%.3f, V(k3)=%.3f", ppp1, ppp2, ppp3));

                                // Tentukan skor dan status
                                double skor = Math.max(ppp1, Math.max(ppp2, ppp3));
                                String ket = "Tepat Waktu";
                                if (skor == ppp2) ket = "Agak Terlambat";
                                else if (skor == ppp3) ket = "Terlambat";

                                // Penanganan kasus jika tidak ada data sama sekali (pembagian 0/0 -> NaN)
                                if (Double.isNaN(skor) || Double.isInfinite(skor) || (perobat1 == 0 && perobat2 == 0 && perobat3 == 0)) {
                                    skor = 0;
                                    ket = "Belum Ada Data";
                                    Log.d(TAG, "    Kasus Khusus: Tidak ada data untuk obat '" + obat + "', skor diatur ke 0.");
                                }

                                Log.d(TAG, String.format(Locale.US, "    HASIL AKHIR: Skor=%.3f, Status=%s", skor, ket));

                                // Simpan hasil ke Firebase
                                DatabaseReference skorRef = mDatabase.child("skor").child(currentDate).child(obat);
                                Map<String, Object> skorData = new HashMap<>();
                                skorData.put("skor", String.format(Locale.US, "%.3f", skor));
                                skorData.put("status", ket);
                                skorRef.setValue(skorData);
                                Log.d(TAG, "    -> Skor dan status untuk '" + obat + "' pada " + currentDate + " disimpan ke Firebase.");
                            }
                        }
                        Log.d(TAG, "\n===== PROSES PERHITUNGAN SKOR SELESAI =====");
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "[LANGKAH 2] GAGAL: Gagal membaca 'waktuminum_record'", databaseError.toException());
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "[LANGKAH 1] GAGAL: Gagal membaca 'aturjadwal'", databaseError.toException());
            }
        });
    }

    /**
     * Method untuk mengkonversi status menjadi nilai Y-axis
     * Tepat Waktu = 3 (atas)
     * Agak Terlambat = 2 (tengah)
     * Terlambat = 1 (bawah)
     * Belum Ada Data = 0 (paling bawah)
     */
    private float getYValueFromStatus(String status) {
        switch (status) {
            case "Tepat Waktu":
                return 3f;
            case "Agak Terlambat":
                return 2f;
            case "Terlambat":
                return 1f;
            case "Belum Ada Data":
            default:
                return 0f;
        }
    }

    /**
     * Custom formatter untuk Y-axis yang menampilkan label kategori
     */
    private class CategoryAxisValueFormatter extends ValueFormatter {
        @Override
        public String getFormattedValue(float value) {
            switch ((int) value) {
                case 3:
                    return "Tepat Waktu";
                case 2:
                    return "Agak Terlambat";
                case 1:
                    return "Terlambat";
                case 0:
                    return "Belum Ada Data";
                default:
                    return "";
            }
        }
    }

    private void grafikMedicationData() {
        mDatabase.child("skor").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                Map<String, ArrayList<Entry>> medicationEntriesMap = new HashMap<>();
                ArrayList<String> dateLabels = new ArrayList<>();
                int index = 0;

                // Clear previous data
                medicationDateLabelsMap.clear();
                medicationStatusMap.clear();

                // Urutkan tanggal sebelum diproses untuk grafik
                TreeMap<String, DataSnapshot> sortedDates = new TreeMap<>();
                for (DataSnapshot dateSnapshot : dataSnapshot.getChildren()) {
                    sortedDates.put(dateSnapshot.getKey(), dateSnapshot);
                }

                for (DataSnapshot dateSnapshot : sortedDates.values()) {
                    String date = dateSnapshot.getKey();
                    try {
                        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyyMMdd", Locale.US);
                        SimpleDateFormat outputFormat = new SimpleDateFormat("d-MMM-yyyy", Locale.US);
                        String formattedDate = outputFormat.format(inputFormat.parse(date));
                        dateLabels.add(formattedDate);
                    } catch (Exception e) {
                        dateLabels.add(date); // fallback jika parsing gagal
                    }

                    for (DataSnapshot medicationSnapshot : dateSnapshot.getChildren()) {
                        String medication = medicationSnapshot.getKey();
                        String status = medicationSnapshot.child("status").getValue(String.class);

                        if (status == null) {
                            status = "Belum Ada Data";
                        }

                        // Konversi status menjadi nilai Y berdasarkan kategori
                        float yValue = getYValueFromStatus(status);

                        // Simpan data untuk setiap obat
                        if (!medicationEntriesMap.containsKey(medication)) {
                            medicationEntriesMap.put(medication, new ArrayList<>());
                        }
                        medicationEntriesMap.get(medication).add(new Entry(index, yValue));

                        // Simpan label tanggal untuk setiap obat
                        if (!medicationDateLabelsMap.containsKey(medication)) {
                            medicationDateLabelsMap.put(medication, new ArrayList<>());
                        }
                        medicationDateLabelsMap.get(medication).add(date);

                        // Simpan status untuk setiap obat dan tanggal
                        if (!medicationStatusMap.containsKey(medication)) {
                            medicationStatusMap.put(medication, new HashMap<>());
                        }
                        medicationStatusMap.get(medication).put(date, status);
                    }
                    index++;
                }

                int[] colors = {Color.BLUE, Color.GREEN, Color.RED, Color.MAGENTA, Color.CYAN, Color.BLACK};
                LineChart[] charts = {lineChart1, lineChart2, lineChart3, lineChart4, lineChart5, lineChart6};
                List<String> medicationNames = new ArrayList<>(medicationEntriesMap.keySet());

                Collections.sort(medicationNames, new Comparator<String>() {
                    @Override
                    public int compare(String o1, String o2) {
                        // Ambil karakter setelah '+'
                        char c1 = o1.substring(o1.indexOf('+') + 1).charAt(0);
                        char c2 = o2.substring(o2.indexOf('+') + 1).charAt(0);
                        return Character.compare(c1, c2);
                    }
                });

                for (int i = 0; i < charts.length; i++) {
                    if (i < medicationNames.size()) {
                        String medName = medicationNames.get(i);
                        ArrayList<Entry> entries = medicationEntriesMap.get(medName);

                        LineDataSet dataSet = new LineDataSet(entries, medName);
                        dataSet.setColor(colors[i % colors.length]);
                        dataSet.setValueTextColor(Color.BLACK);
                        dataSet.setCircleColor(colors[i % colors.length]);
                        dataSet.setCircleRadius(4f);
                        dataSet.setLineWidth(1.8f);
                        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

                        dataSet.setDrawValues(false);
                        LineData lineData = new LineData(dataSet);
                        charts[i].setData(lineData);
                        setupXAxis(charts[i], dateLabels);
                        setupYAxis(charts[i]); // Setup Y-axis untuk kategori

                        charts[i].setDragEnabled(true);
                        charts[i].setScaleEnabled(true);
                        charts[i].setScaleXEnabled(true);
                        charts[i].setScaleYEnabled(true);
                        charts[i].setPinchZoom(false);
                        charts[i].setDoubleTapToZoomEnabled(false);
                        charts[i].setVisibleXRangeMaximum(3f); // tampilkan 5 tanggal sekaligus

                        charts[i].setVisibility(View.VISIBLE);
                        charts[i].invalidate();

                        Legend legend = charts[i].getLegend();
                        legend.setEnabled(true);

                        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP); // Tetap di bawah
                        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT); // Tengah
                        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
                        legend.setDrawInside(true); // Ini penting: letakkan di dalam area grafik
                        legend.setYOffset(8f); // Naikkan posisi legend ke atas
                        legend.setTextSize(11f);

                        // Set listener untuk click pada chart
                        setupChartClickListener(charts[i], medName);

                        charts[i].setVisibility(View.VISIBLE);
                        charts[i].invalidate();
                    } else {
                        charts[i].setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("MainActivity", "Gagal membaca data skor dari Firebase", databaseError.toException());
            }
        });
    }

    private void setupChartClickListener(LineChart chart, String medicationName) {
        chart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry entry, Highlight highlight) {
                // Ambil index dari entry yang diklik
                int index = (int) entry.getX();

                // Ambil tanggal berdasarkan index
                ArrayList<String> dateLabels = medicationDateLabelsMap.get(medicationName);
                if (dateLabels != null && index < dateLabels.size()) {
                    String selectedDate = dateLabels.get(index);

                    // Ambil status berdasarkan obat dan tanggal
                    Map<String, String> statusMap = medicationStatusMap.get(medicationName);
                    String status = statusMap != null ? statusMap.get(selectedDate) : "Tidak Diketahui";

                    // Tampilkan popup dengan informasi (tanpa menampilkan nilai Y numerik)
                    showScorePopup(chart, medicationName, selectedDate, status);
                }
            }

            @Override
            public void onNothingSelected() {
                // Tidak ada yang dipilih
            }
        });
    }

    private void showScorePopup(View anchor, String medicationName, String date, String status) {
        PopupMenu popupMenu = new PopupMenu(this, anchor, Gravity.NO_GRAVITY);

        // Buat menu item terpisah untuk setiap informasi agar menurun
        popupMenu.getMenu().add(0, 0, 0, "Obat: " + medicationName);
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyyMMdd", Locale.US);
            SimpleDateFormat outputFormat = new SimpleDateFormat("d-MMM-yyyy", Locale.US);
            String formattedDate = outputFormat.format(inputFormat.parse(date));
            popupMenu.getMenu().add(0, 1, 1, "Tanggal: " + formattedDate);
        } catch (Exception e) {
            popupMenu.getMenu().add(0, 1, 1, "Tanggal: " + date); // fallback
        }
        SpannableString statusSpannable = new SpannableString("Prediksi pasien akan " + status);
        statusSpannable.setSpan(new StyleSpan(Typeface.BOLD_ITALIC),
                "Prediksi pasien akan ".length(),
                statusSpannable.length(),
                0);
        popupMenu.getMenu().add(0, 2, 2, statusSpannable);

// Bold + Italic untuk medicationName
        SpannableString medSpannable = new SpannableString("untuk obat " + medicationName + " selanjutnya");
        medSpannable.setSpan(new StyleSpan(Typeface.BOLD_ITALIC),
                "untuk obat ".length(),
                "untuk obat ".length() + medicationName.length(),
                0);
        popupMenu.getMenu().add(0, 3, 3, medSpannable);

        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                if (item.getItemId() == 4) {
                    // Tutup popup
                    return true;
                }
                return false;
            }
        });

        popupMenu.show();
    }

    private void setupXAxis(LineChart lineChart, ArrayList<String> dateLabels) {
        XAxis xAxis = lineChart.getXAxis();
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(dateLabels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setLabelRotationAngle(0);
        xAxis.setTextSize(9f);
        xAxis.setYOffset(10f); // jarak label dari grafik

        lineChart.setExtraBottomOffset(30f); // opsional: beri padding bawah
        lineChart.setExtraTopOffset(40f);
        lineChart.setExtraRightOffset(27f);
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getDescription().setEnabled(false);
        lineChart.animateX(1000);

    }

    /**
     * Setup Y-axis dengan kategori custom
     */
    private void setupYAxis(LineChart lineChart) {
        YAxis leftAxis = lineChart.getAxisLeft();

        // Set minimum dan maximum untuk Y-axis
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(3f);
        leftAxis.setTextSize(9f); // ukuran label diperkecil

        // Set granularity agar hanya menampilkan nilai kategori
        leftAxis.setGranularity(1f);

        // Set custom formatter untuk menampilkan label kategori
        leftAxis.setValueFormatter(new CategoryAxisValueFormatter());

        // Set jumlah label yang ditampilkan
        leftAxis.setLabelCount(4, true);

        // Disable right axis
        lineChart.getAxisRight().setEnabled(false);

        // Set grid lines untuk memisahkan kategori
        leftAxis.setDrawGridLines(true);
        leftAxis.setGridColor(Color.LTGRAY);
        leftAxis.setGridLineWidth(4f);
    }

    private void setUpPeriodicCheck() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, PushNotif.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    System.currentTimeMillis(),
                    10000, // 10 detik
                    pendingIntent
            );
        }
    }

    private void showPopupMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor, Gravity.START);
        popupMenu.getMenuInflater().inflate(R.menu.menu_main, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_atur_jadwal) {
                startActivity(new Intent(MainActivity.this, AturJadwalActivity.class));
                return true;
            } else if (id == R.id.menu_record_minum_obat) {
                startActivity(new Intent(MainActivity.this, RecordActivity.class));
                return true;
            } else if (id == R.id.menu_dashboard) {
                // Tidak perlu reload, sudah di halaman ini
                return true;
            } else if (id == R.id.menu_tts) {
                startActivity(new Intent(MainActivity.this, TTSActivity.class));
                return true;
            } else if (id == R.id.menu_logout) {
                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                return true;
            }
            return false;
        });

        popupMenu.show();
    }
}