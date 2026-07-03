package org.example

object ExampleData {
    
    val exampleEventJson = """
        {
            "event": "purchase_completed",
            "timestamp": "2024-01-15T14:30:00Z",
            "user_id": "user_12345",
            "session_id": "session_abcde",
            "properties": {
                "order_id": "order_67890",
                "total_amount": 149.99,
                "currency": "USD",
                "items": [
                    {
                        "product_id": "prod_001",
                        "product_name": "Wireless Headphones",
                        "quantity": 1,
                        "price": 99.99
                    },
                    {
                        "product_id": "prod_002",
                        "product_name": "USB-C Cable",
                        "quantity": 2,
                        "price": 25.00
                    }
                ],
                "payment_method": "credit_card",
                "shipping_address": {
                    "country": "US",
                    "city": "New York"
                },
                "discount_applied": true,
                "discount_code": "SAVE10"
            },
            "context": {
                "app_version": "2.5.1",
                "platform": "ios",
                "device_model": "iPhone 14 Pro"
            }
        }
    """.trimIndent()
    
    val exampleDocumentation = """
        Документация по событию "purchase_completed"
        
        Описание события: Событие отправляется при успешном завершении покупки.
        
        Обязательные параметры:
        1. event (string) - название события, всегда "purchase_completed"
        2. timestamp (string) - время события в формате ISO 8601
        3. user_id (string) - уникальный идентификатор пользователя
        4. session_id (string) - идентификатор сессии
        
        Параметры свойства (properties):
        1. order_id (string) - уникальный идентификатор заказа
        2. total_amount (number) - общая сумма заказа
        3. currency (string) - валюта (USD, EUR, RUB)
        4. items (array) - массив товаров в заказе
           - product_id (string) - идентификатор товара
           - product_name (string) - название товара
           - quantity (number) - количество
           - price (number) - цена за единицу
        5. payment_method (string) - метод оплаты
           Допустимые значения: "credit_card", "paypal", "apple_pay"
        6. shipping_address (object) - адрес доставки
           - country (string) - страна
           - city (string) - город
        7. discount_applied (boolean) - применена ли скидка
        8. discount_code (string) - код скидки (опционально)
        
        Контекстные параметры (context):
        1. app_version (string) - версия приложения
        2. platform (string) - платформа (ios, android, web)
        3. device_model (string) - модель устройства
        
        Пример правильного события:
        {
            "event": "purchase_completed",
            "timestamp": "2024-01-15T14:30:00Z",
            "user_id": "user_12345",
            "session_id": "session_abcde",
            "properties": {
                "order_id": "order_67890",
                "total_amount": 149.99,
                "currency": "USD",
                "items": [...],
                "payment_method": "credit_card",
                "shipping_address": {
                    "country": "US",
                    "city": "New York"
                },
                "discount_applied": true,
                "discount_code": "SAVE10"
            },
            "context": {
                "app_version": "2.5.1",
                "platform": "ios",
                "device_model": "iPhone 14 Pro"
            }
        }
        
        Валидация:
        - total_amount должен быть положительным числом
        - currency должен быть из списка допустимых валют
        - quantity должен быть целым положительным числом
        - price должен быть положительным числом
    """.trimIndent()
    
    val simpleEvent = """
        {
            "event": "button_click",
            "timestamp": "2024-01-15T10:15:00Z",
            "user_id": "user_54321",
            "button_name": "subscribe",
            "page_url": "/pricing"
        }
    """.trimIndent()
    
    val simpleDocumentation = """
        Событие: button_click
        
        Отправляется при клике на любую кнопку в интерфейсе.
        
        Обязательные параметры:
        - event: "button_click"
        - timestamp: время события
        - user_id: идентификатор пользователя
        - button_name: название кнопки
        - page_url: URL страницы
        
        Дополнительные параметры (опционально):
        - element_id: ID HTML элемента
        - screen_resolution: разрешение экрана
        - browser: тип браузера
    """.trimIndent()
    
    fun getEventExample(index: Int): String {
        return when (index) {
            0 -> exampleEventJson
            1 -> simpleEvent
            else -> exampleEventJson
        }
    }
    
    fun getDocumentationExample(index: Int): String {
        return when (index) {
            0 -> exampleDocumentation
            1 -> simpleDocumentation
            else -> exampleDocumentation
        }
    }
}