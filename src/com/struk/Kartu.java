package com.struk;
public abstract class Kartu  {
    private int id;
    private String namaItem;
    private int harga;
    private int qty;

    public Kartu(int id, String namaItem, int harga, int qty) {
        this.id = id;
        this.namaItem = namaItem;
        this.harga = harga;
        this.qty = qty;
    }

    // Constructor
    public Kartu(String namaItem, int harga, int qty) {
        this.namaItem = namaItem;
        this.harga = harga;
        this.qty = qty;
    }

    // Default Constructor
    public Kartu() {
        this.namaItem = "";
        this.harga = 0;
        this.qty = 0;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setNamaItem(String namaItem) {
        this.namaItem = namaItem;
    }
    public String getNamaItem() {
        return namaItem;
    }

    public void setHarga(int harga) {
        this.harga = harga;
    }
    public int getHarga() {
        return harga;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }
    public int getQty() {
        return qty;
    }

    public int getSubtotal() {
        return harga * qty;
    }

    public abstract String getDetailItem();

    public String getTipe() {
        return "Kartu";
    }

    @Override
    public String toString() {
        return namaItem + " - Rp" + harga;
    }
}