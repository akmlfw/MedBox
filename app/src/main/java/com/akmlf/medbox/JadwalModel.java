package com.akmlf.medbox;

public class JadwalModel {
    private String obat;
    private String jadwalGabung;

    public JadwalModel(String obat, String jadwalGabung) {
        this.obat = obat;
        this.jadwalGabung = jadwalGabung;
    }

    public String getObat() {
        return obat;
    }

    public String getJadwalGabung() {
        return jadwalGabung;
    }
}
