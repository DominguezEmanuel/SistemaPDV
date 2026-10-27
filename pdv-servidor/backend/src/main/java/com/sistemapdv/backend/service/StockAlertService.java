package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.StockAlertDTO;
import com.sistemapdv.backend.exception.EmailException;
import com.sistemapdv.backend.utils.StockCambioEstadoEvent;
import com.sistemapdv.backend.utils.enums.EstadoStock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class StockAlertService {

    private final EmailService emailService;

    @Value("${spring.mail.admin}")
    private String adminEmail;

    private static final Logger logger =
            LoggerFactory.getLogger(StockAlertService.class);

    public StockAlertService(EmailService emailService) {
        this.emailService = emailService;
    }

    /**
     * Verifica que el registro haya cambiado de estado a 'STOCK_BAJO' o 'SIN_STOCK' y
     * solicita a emailService enviar una notificación de alerta de stock al propietario
     * Esta función es asíncrona para no retrasar la respuesta de la solicitud de movimientoStock
     *
     * @param event Registro de Stock
     */
    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void procesarCambioEstado(StockCambioEstadoEvent event){

        StockAlertDTO stock = event.stock();

        if (stock.getEstado() != EstadoStock.STOCK_BAJO &&
                stock.getEstado() != EstadoStock.SIN_STOCK) {
            return;
        }

        try{
            emailService.sendStockAlert(adminEmail, stock);
        }catch (EmailException e){
            logger.error(
                    "No se pudo enviar la alerta de stock para el producto {}",
                    stock.getProducto(), e
            );
        }
    }
}
