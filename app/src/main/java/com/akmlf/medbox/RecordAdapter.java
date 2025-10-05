package com.akmlf.medbox;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import java.util.List;

public class RecordAdapter extends BaseAdapter {
    private Context context;
    private List<RecordModel> recordList;

    public RecordAdapter(Context context, List<RecordModel> recordList) {
        this.context = context;
        this.recordList = recordList;
    }

    @Override
    public int getCount() { return recordList.size(); }

    @Override
    public Object getItem(int position) { return recordList.get(position); }

    @Override
    public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_record, parent, false);
        }

        TextView tvTanggal = convertView.findViewById(R.id.tv_record_tanggal);
        TextView tvObat = convertView.findViewById(R.id.tv_record_obat);
        TextView tvDetail = convertView.findViewById(R.id.tv_record_detail);

        RecordModel record = recordList.get(position);

        tvTanggal.setText(formatTanggal(record.getTanggal()));
        tvObat.setText(record.getNamaObat());
        String detailText = "Diminum pukul " + record.getWaktuMinum() + " - " + record.getStatus();
        tvDetail.setText(detailText);

        return convertView;
    }

    // Fungsi bantuan untuk mengubah format tanggal YYYYMMDD menjadi YYYY-MM-DD
    private String formatTanggal(String tanggalStr) {
        if (tanggalStr != null && tanggalStr.length() == 8) {
            return tanggalStr.substring(0, 4) + "-" + tanggalStr.substring(4, 6) + "-" + tanggalStr.substring(6, 8);
        }
        return tanggalStr;
    }
}