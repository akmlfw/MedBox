package com.akmlf.medbox;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class PushNotif extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // ==================================================================
        // BAGIAN KODE LAMA ANDA (TETAP BERFUNGSI SEPERTI SEBELUMNYA)
        // Mengecek status minum obat (Tepat Waktu, Terlambat, dll.)
        // ==================================================================
        DatabaseReference dbRefWaktuMinum = FirebaseDatabase.getInstance().getReference("waktuminum");
        dbRefWaktuMinum.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot obatSnapshot : snapshot.getChildren()) {
                    String namaObat = obatSnapshot.child("obat").getValue(String.class);
                    for (int i = 1; i <= 3; i++) {
                        String ketKey = "ket" + i;
                        String pushKey = "push" + i;

                        String ket = obatSnapshot.child(ketKey).getValue(String.class);
                        String push = obatSnapshot.child(pushKey).getValue(String.class);

                        if (ket != null && !ket.equals("0") && (push == null || push.isEmpty())) {
                            String status = "";
                            switch (ket) {
                                case "1":
                                    status = "Tepat Waktu";
                                    break;
                                case "2":
                                    status = "Agak Terlambat";
                                    break;
                                case "3":
                                    status = "Terlambat";
                                    break;
                                default:
                                    continue;
                            }

                            String judul = "Status Minum Obat"; // Judul notifikasi bisa diubah
                            String isi = namaObat.replace("+", " ") + ": " + status;
                            showNotification(context, judul, isi, (int) System.currentTimeMillis());
                            obatSnapshot.getRef().child(pushKey).setValue("1");
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("PushNotif", "Error reading waktuminum: " + error.getMessage());
            }
        });

        // ==================================================================
        // --- AWAL BAGIAN KODE BARU ---
        // Mengecek jadwal yang terlewat (lebih dari 30 menit belum diminum)
        // ==================================================================
        cekJadwalTerlewat(context);
    }

    private void cekJadwalTerlewat(Context context) {
        // 1. Tentukan tanggal hari ini untuk path database
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        String tanggalHariIni = dateFormat.format(new Date());

        // 2. Referensi ke 'aturjadwal' dan 'waktuminum_record' untuk hari ini
        DatabaseReference refAturJadwal = FirebaseDatabase.getInstance().getReference("aturjadwal");
        DatabaseReference refRecordHariIni = FirebaseDatabase.getInstance().getReference("waktuminum_record").child(tanggalHariIni);

        refAturJadwal.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshotJadwal) {
                // Setelah mendapatkan semua jadwal, kita periksa record minum obat hari ini
                refRecordHariIni.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshotRecord) {
                        Calendar waktuSekarang = Calendar.getInstance();

                        // Loop setiap obat di 'aturjadwal'
                        for (DataSnapshot obatJadwalSnapshot : snapshotJadwal.getChildren()) {
                            String namaObat = obatJadwalSnapshot.getKey();
                            if (namaObat == null) continue;

                            // Loop setiap kemungkinan jadwal (jadwal1, jadwal2, jadwal3)
                            for (int i = 1; i <= 3; i++) {
                                String jadwalKey = "jadwal" + i;
                                String waktuKey = "waktu" + i;
                                String flagNotifKey = "notif_terlewat_dikirim" + i; // Flag baru

                                String jadwalString = obatJadwalSnapshot.child(jadwalKey).getValue(String.class);

                                // Lanjutkan hanya jika jadwal ada dan tidak kosong
                                if (jadwalString != null && !jadwalString.isEmpty()) {
                                    try {
                                        // 3. Tentukan waktu deadline (jadwal + 30 menit)
                                        String[] jamMenit = jadwalString.split(":");
                                        Calendar waktuJadwal = Calendar.getInstance();
                                        waktuJadwal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(jamMenit[0]));
                                        waktuJadwal.set(Calendar.MINUTE, Integer.parseInt(jamMenit[1]));
                                        waktuJadwal.set(Calendar.SECOND, 0);

                                        Calendar waktuDeadline = (Calendar) waktuJadwal.clone();
                                        waktuDeadline.add(Calendar.MINUTE, 30);

                                        // 4. Periksa kondisi untuk mengirim notifikasi
                                        boolean sudahMinum = snapshotRecord.child(namaObat).child(waktuKey).exists();
                                        boolean notifSudahDikirim = snapshotRecord.child(namaObat).child(flagNotifKey).exists();

                                        // KIRIM NOTIF JIKA:
                                        // - Waktu sekarang sudah melewati deadline (jadwal + 30 menit)
                                        // - Obat belum diminum (tidak ada 'waktuX' di record)
                                        // - Notifikasi untuk jadwal ini belum pernah dikirim
                                        if (waktuSekarang.after(waktuDeadline) && !sudahMinum && !notifSudahDikirim) {
                                            String judul = "⚠️ Jangan Lupa Minum Obat!";
                                            String isi = "Anda belum minum " + namaObat.replace("+F", "").replace("+", " ") + " untuk jadwal " + jadwalString;

                                            // ID notifikasi dibuat unik per obat per jadwal agar tidak menimpa notifikasi lain
                                            int notificationId = (namaObat + i).hashCode();
                                            showNotification(context, judul, isi, notificationId);

                                            // 5. Set flag agar notifikasi tidak dikirim berulang kali
                                            refRecordHariIni.child(namaObat).child(flagNotifKey).setValue(true);
                                        }

                                    } catch (Exception e) {
                                        Log.e("PushNotif", "Error parsing jadwal: " + jadwalString + " untuk obat " + namaObat);
                                    }
                                }
                            }
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e("PushNotif", "Error reading waktuminum_record: " + error.getMessage());
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("PushNotif", "Error reading aturjadwal: " + error.getMessage());
            }
        });
    }

    private void showNotification(Context context, String title, String text, int notificationId) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "medication_channel")
                .setSmallIcon(R.drawable.logo_splash)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text)) // Agar teks notifikasi tidak terpotong
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true); // Menutup notifikasi saat di-tap

        notificationManager.notify(notificationId, builder.build());
    }
}