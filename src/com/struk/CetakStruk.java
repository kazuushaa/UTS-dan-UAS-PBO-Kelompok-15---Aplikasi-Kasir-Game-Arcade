package com.struk;

public interface CetakStruk {
    void cetakStruk(); 

    default void cetak(Transaksi trx) {
        if (trx != null) {
            trx.cetakStruk();
        }
    }
}
