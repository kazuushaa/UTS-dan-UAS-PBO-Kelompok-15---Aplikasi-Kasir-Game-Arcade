package com.struk;
import java.util.Scanner;

public class Operator {
    Scanner input = new Scanner(System.in);
    private int id;
    private String namaOperator;
    private String terminal;

    public Operator(int id, String nama, String term) {
        this.id = id;
        this.namaOperator = nama;
        this.terminal = term;
    }

    public Operator(String nama, String term) {
        this.namaOperator = nama;
        this.terminal = term;
    }

    public Operator() {
            System.out.print("Masukkan Nama Operator : ");
            setNamaOperator(input.nextLine());
            System.out.print("Masukkan Terminal : ");
            setTerminal(input.nextLine());
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNamaOperator() { 
        return namaOperator; }
    public void setNamaOperator(String nama) { 
        this.namaOperator = nama; }
    
    public String getTerminal() { 
        return terminal; }
    public void setTerminal(String term) { 
        this.terminal = term; }

    @Override
    public String toString() {
        return (namaOperator != null ? namaOperator : "") + " (" + (terminal != null ? terminal : "") + ")";
    }
}