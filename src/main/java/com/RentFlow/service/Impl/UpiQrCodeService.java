package com.RentFlow.service.Impl;

import java.io.ByteArrayOutputStream;
import java.util.Base64;

import org.springframework.stereotype.Service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.client.j2se.MatrixToImageWriter;

@Service
public class UpiQrCodeService {

    public String generateQrCodeBase64(String upiPaymentLink) {

        try {
            BitMatrix matrix = new MultiFormatWriter().encode(
                    upiPaymentLink,
                    BarcodeFormat.QR_CODE,
                    350,
                    350
            );

            ByteArrayOutputStream outputStream =
                    new ByteArrayOutputStream();

            MatrixToImageWriter.writeToStream(
                    matrix,
                    "PNG",
                    outputStream
            );

            return Base64.getEncoder().encodeToString(
                    outputStream.toByteArray()
            );

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Unable to generate UPI QR code",
                    ex
            );
        }
    }
}