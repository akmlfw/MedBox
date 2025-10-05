package com.akmlf.medbox;

public class RecordModel {
    private String tanggal;
    private String namaObat;
    private String waktuMinum;
    private String status;

    public RecordModel(String tanggal, String namaObat, String waktuMinum, String status) {
        this.tanggal = tanggal;
        this.namaObat = namaObat;
        this.waktuMinum = waktuMinum;
        this.status = status;
    }

    public String getTanggal() { return tanggal; }
    public String getNamaObat() { return namaObat; }
    public String getWaktuMinum() { return waktuMinum; }
    public String getStatus() { return status; }
}