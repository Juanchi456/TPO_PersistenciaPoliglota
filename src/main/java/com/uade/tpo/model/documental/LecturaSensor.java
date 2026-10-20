package com.uade.tpo.model.documental;

import java.time.LocalDateTime;

/**
 * Entidad LecturaSensor / Colección LecturasIoT (Motor Documental - MongoDB).
 * Modela series temporales de telemetría de alta frecuencia y geoposicionamiento.
 */
public class LecturaSensor {
    private String idLectura;
    private SensorIoT sensor;
    private LocalDateTime fechaYHora;
    private Double temperatura;
    private Double humedad;
    private Double vibracion;
    private PosicionGps posicionGps;
    private Double nivelBateria;
    private String idContenedor;

    public LecturaSensor() {
    }

    public LecturaSensor(String idLectura, SensorIoT sensor, LocalDateTime fechaYHora, Double temperatura,
                         Double humedad, Double vibracion, PosicionGps posicionGps, Double nivelBateria, String idContenedor) {
        this.idLectura = idLectura;
        this.sensor = sensor;
        this.fechaYHora = fechaYHora;
        this.temperatura = temperatura;
        this.humedad = humedad;
        this.vibracion = vibracion;
        this.posicionGps = posicionGps;
        this.nivelBateria = nivelBateria;
        this.idContenedor = idContenedor;
    }

    public String getIdLectura() {
        return idLectura;
    }

    public void setIdLectura(String idLectura) {
        this.idLectura = idLectura;
    }

    public SensorIoT getSensor() {
        return sensor;
    }

    public void setSensor(SensorIoT sensor) {
        this.sensor = sensor;
    }

    public LocalDateTime getFechaYHora() {
        return fechaYHora;
    }

    public void setFechaYHora(LocalDateTime fechaYHora) {
        this.fechaYHora = fechaYHora;
    }

    public Double getTemperatura() {
        return temperatura;
    }

    public void setTemperatura(Double temperatura) {
        this.temperatura = temperatura;
    }

    public Double getHumedad() {
        return humedad;
    }

    public void setHumedad(Double humedad) {
        this.humedad = humedad;
    }

    public Double getVibracion() {
        return vibracion;
    }

    public void setVibracion(Double vibracion) {
        this.vibracion = vibracion;
    }

    public PosicionGps getPosicionGps() {
        return posicionGps;
    }

    public void setPosicionGps(PosicionGps posicionGps) {
        this.posicionGps = posicionGps;
    }

    public Double getNivelBateria() {
        return nivelBateria;
    }

    public void setNivelBateria(Double nivelBateria) {
        this.nivelBateria = nivelBateria;
    }

    public String getIdContenedor() {
        return idContenedor;
    }

    public void setIdContenedor(String idContenedor) {
        this.idContenedor = idContenedor;
    }

    @Override
    public String toString() {
        return "LecturaSensor{" +
                "idLectura='" + idLectura + '\'' +
                ", idContenedor='" + idContenedor + '\'' +
                ", fechaYHora=" + fechaYHora +
                ", temp=" + temperatura + "°C" +
                ", humedad=" + humedad + "%" +
                ", bateria=" + nivelBateria + "%" +
                ", gps=" + posicionGps +
                '}';
    }
}
