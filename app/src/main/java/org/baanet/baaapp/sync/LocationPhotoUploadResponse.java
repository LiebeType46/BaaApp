package org.baanet.baaapp.sync;

public class LocationPhotoUploadResponse {

    public String resCode;
    @com.google.gson.annotations.SerializedName(value = "serverPostNo", alternate = {"serverLocationId"})
    public Long serverPostNo;
    public String photoPath;

    public boolean isOk() {
        return "OK".equals(resCode);
    }
}
