package com.uade.tpo.model.documental;

import java.util.Arrays;
import java.util.List;

/**
 * Objeto embebido para GeoJSON Point en MongoDB (índice 2dsphere).
 * Formato GeoJSON: { "type": "Point", "coordinates": [longitud, latitud] }
 */
public class PosicionGps {
    private String type = "Point";
    private List<Double> coordinates; // [longitud, latitud]

    public PosicionGps() {
    }

    public PosicionGps(double longitud, double latitud) {
        this.type = "Point";
        this.coordinates = Arrays.asList(longitud, latitud);
    }

    public PosicionGps(String type, List<Double> coordinates) {
        this.type = type != null ? type : "Point";
        this.coordinates = coordinates;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public List<Double> getCoordinates() {
        return coordinates;
    }

    public void setCoordinates(List<Double> coordinates) {
        this.coordinates = coordinates;
    }

    public Double getLongitud() {
        return (coordinates != null && !coordinates.isEmpty()) ? coordinates.get(0) : null;
    }

    public Double getLatitud() {
        return (coordinates != null && coordinates.size() > 1) ? coordinates.get(1) : null;
    }

    @Override
    public String toString() {
        return String.format("[Lon: %.4f, Lat: %.4f]", getLongitud(), getLatitud());
    }
}
