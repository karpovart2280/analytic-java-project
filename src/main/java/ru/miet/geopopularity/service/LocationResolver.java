package ru.miet.geopopularity.service;

import ru.miet.geopopularity.dto.DataPacket;
import ru.miet.geopopularity.dto.GeoLocation;

/**
 * Сервис для определения и валидации геолокации на основе входящего пакета данных.
 * Реализует логику сравнения координат, полученных по IP и по текстовому адресу.
 */
public interface LocationResolver {
    
    /**
     * Анализирует пакет данных, геокодирует IP и/или адрес, 
     * проверяет их на соответствие и возвращает итоговую геолокацию.
     *
     * @param packet входящий пакет данных от клиентского приложения
     * @return объект GeoLocation с определенными координатами и источником (LocationSource)
     */
    GeoLocation resolve(DataPacket packet);
}
