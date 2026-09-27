package ru.miet.geopopularity.util;

import java.lang.reflect.Field;

/**
 * Утилита для проверки приватности данных через рефлексию.
 * Реально проверяет все поля объекта на наличие чувствительной информации.
 */
public class PrivacyVerifier {

    /**
     * Проверяет, что в объекте и всех его вложенных объектах 
     * отсутствует указанная чувствительная строка (например, IP-адрес).
     * 
     * @param object объект для проверки
     * @param sensitiveData чувствительная строка (IP, email и т.д.)
     * @return true, если данные НЕ найдены (приватность соблюдена)
     */
    public static boolean isPrivate(Object object, String sensitiveData) {
        if (object == null || sensitiveData == null) {
            return true;
        }
        
        try {
            return !containsSensitiveData(object, sensitiveData, 0);
        } catch (Exception e) {
            // Если рефлексия не сработала — считаем приватность нарушенной
            return false;
        }
    }

    private static boolean containsSensitiveData(Object obj, String sensitive, int depth) 
            throws IllegalAccessException {
        // Ограничиваем глубину, чтобы не уйти в бесконечную рекурсию
        if (depth > 3 || obj == null) {
            return false;
        }
        
        Class<?> clazz = obj.getClass();
        
        // Проверяем все поля объекта (включая private)
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true); // Получаем доступ к private полям
            Object value = field.get(obj);
            
            if (value == null) {
                continue;
            }
            
            // Если поле — строка, проверяем её содержимое
            if (value instanceof String) {
                if (((String) value).contains(sensitive)) {
                    System.err.println("⚠️ НАРУШЕНИЕ: поле '" + field.getName() 
                            + "' содержит чувствительные данные: " + sensitive);
                    return true;
                }
            }
            // Если поле — объект, рекурсивно проверяем его
            else if (!isPrimitiveOrWrapper(value.getClass())) {
                if (containsSensitiveData(value, sensitive, depth + 1)) {
                    return true;
                }
            }
        }
        
        return false;
    }

    private static boolean isPrimitiveOrWrapper(Class<?> clazz) {
        return clazz.isPrimitive() 
                || clazz == String.class 
                || Number.class.isAssignableFrom(clazz)
                || clazz == Boolean.class 
                || clazz == Character.class;
    }
}