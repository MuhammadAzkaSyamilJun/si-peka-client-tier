package com.sipeka.client.model;

/**
 * Kontrak untuk entitas yang memiliki primary key integer.
 */
public interface Identifiable {
    int getId();

    void setId(int id);
}
