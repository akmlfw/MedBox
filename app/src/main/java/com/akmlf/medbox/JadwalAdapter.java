package com.akmlf.medbox;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

public class JadwalAdapter extends BaseAdapter {

    private Context context;
    private List<JadwalModel> dataList;

    public JadwalAdapter(Context context, List<JadwalModel> dataList) {
        this.context = context;
        this.dataList = dataList;
    }

    @Override
    public int getCount() {
        return dataList.size();
    }

    @Override
    public Object getItem(int position) {
        return dataList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    static class ViewHolder {
        TextView tvObat, tvJadwal;
        Button btnDelete;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_jadwal, parent, false);
            holder = new ViewHolder();
            holder.tvObat = convertView.findViewById(R.id.tv_obat);
            holder.tvJadwal = convertView.findViewById(R.id.tv_jadwal);
            holder.btnDelete = convertView.findViewById(R.id.btn_delete);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        JadwalModel item = dataList.get(position);
        holder.tvObat.setText(item.getObat());
        holder.tvJadwal.setText(item.getJadwalGabung());

        // Aksi tombol delete
        final int pos = position;
        holder.btnDelete.setOnClickListener(v -> {
            JadwalModel jadwal = dataList.get(pos);
            String namaObat = jadwal.getObat();

            DatabaseReference aturJadwalRef = FirebaseDatabase.getInstance().getReference("aturjadwal");
            DatabaseReference waktuMinumRef = FirebaseDatabase.getInstance().getReference("waktuminum");
            // --- PERUBAHAN 1: Tambahkan reference ke waktuminum_record ---
            DatabaseReference waktuMinumRecordRef = FirebaseDatabase.getInstance().getReference("waktuminum_record");
            DatabaseReference skorRef = FirebaseDatabase.getInstance().getReference("skor");

            // Hapus dari aturjadwal
            aturJadwalRef.child(namaObat).removeValue().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    // Hapus dari waktuminum
                    waktuMinumRef.child(namaObat).removeValue().addOnCompleteListener(task2 -> {
                        if (task2.isSuccessful()) {

                            // --- PERUBAHAN 2: Tambahkan logika hapus untuk waktuminum_record ---
                            waktuMinumRecordRef.addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot recordSnapshot) {
                                    for (DataSnapshot dateSnapshot : recordSnapshot.getChildren()) {
                                        dateSnapshot.getRef().child(namaObat).removeValue();
                                    }

                                    // Lanjutkan menghapus dari skor SETELAH record dihapus
                                    skorRef.addListenerForSingleValueEvent(new ValueEventListener() {
                                        @Override
                                        public void onDataChange(@NonNull DataSnapshot skorSnapshot) {
                                            for (DataSnapshot dateSnapshot : skorSnapshot.getChildren()) {
                                                dateSnapshot.getRef().child(namaObat).removeValue();
                                            }

                                            Toast.makeText(context, "Data berhasil dihapus", Toast.LENGTH_SHORT).show();

                                            if (pos >= 0 && pos < dataList.size()) {
                                                dataList.remove(pos);
                                                notifyDataSetChanged();
                                            }
                                        }

                                        @Override
                                        public void onCancelled(@NonNull DatabaseError databaseError) {
                                            Toast.makeText(context, "Gagal menghapus data dari skor", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                }

                                @Override
                                public void onCancelled(@NonNull DatabaseError databaseError) {
                                    Toast.makeText(context, "Gagal menghapus data dari waktuminum_record", Toast.LENGTH_SHORT).show();
                                }
                            });
                        } else {
                            Toast.makeText(context, "Gagal menghapus data dari waktuminum", Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    Toast.makeText(context, "Gagal menghapus data dari aturjadwal", Toast.LENGTH_SHORT).show();
                }
            });
        });

        return convertView;
    }
}