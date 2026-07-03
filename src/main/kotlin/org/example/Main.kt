package org.example

import javax.swing.*
import java.awt.*
import java.awt.event.ActionEvent
import java.awt.event.ActionListener

fun main() {
    SwingUtilities.invokeLater {
        AnalyticsComparisonApp().createAndShowGUI()
    }
}

class AnalyticsComparisonApp {
    private lateinit var eventTextArea: JTextArea
    private lateinit var documentationTextArea: JTextArea
    private lateinit var resultTextArea: JTextArea
    private lateinit var statusLabel: JLabel
    private lateinit var apiKeyField: JTextField
    private var useApiKey = false
    
    fun createAndShowGUI() {
        // Создание главного окна
        val frame = JFrame("Аналитика: Сравнение событий с документацией")
        frame.defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        frame.setSize(1400, 900)
        
        // Создание панели с BorderLayout
        val mainPanel = JPanel(BorderLayout(10, 10))
        mainPanel.border = BorderFactory.createEmptyBorder(10, 10, 10, 10)
        
        // Верхняя панель с заголовком и статусом
        val topPanel = JPanel(BorderLayout())
        
        val titlePanel = JPanel()
        val titleLabel = JLabel("📊 Аналитика: Сравнение событий с документацией")
        titleLabel.font = Font("Arial", Font.BOLD, 20)
        titlePanel.add(titleLabel)
        
        statusLabel = JLabel("Готов к работе")
        statusLabel.font = Font("Arial", Font.PLAIN, 12)
        statusLabel.foreground = Color.DARK_GRAY
        
        // Панель для API ключа
        val apiKeyPanel = JPanel(FlowLayout(FlowLayout.LEFT, 5, 5))
        val apiKeyLabel = JLabel("API ключ DeepSeek:")
        apiKeyField = JTextField(40)
        apiKeyField.toolTipText = "Введите API ключ от DeepSeek (оставьте пустым для локального анализа)"
        
        val useApiCheckbox = JCheckBox("Использовать API")
        useApiCheckbox.addActionListener {
            useApiKey = useApiCheckbox.isSelected
            apiKeyField.isEnabled = useApiKey
            statusLabel.text = if (useApiKey) "API режим активирован" else "Локальный режим анализа"
        }
        
        apiKeyPanel.add(apiKeyLabel)
        apiKeyPanel.add(apiKeyField)
        apiKeyPanel.add(useApiCheckbox)
        
        topPanel.add(titlePanel, BorderLayout.NORTH)
        topPanel.add(apiKeyPanel, BorderLayout.CENTER)
        topPanel.add(statusLabel, BorderLayout.SOUTH)
        
        // Центральная панель с двумя областями ввода
        val centerPanel = JPanel(GridLayout(1, 2, 15, 15))
        
        // Левая панель: Событие
        val eventPanel = createInputPanel(
            "📋 Событие аналитики",
            "Вставьте сюда событие аналитики (JSON или текст)...",
            true,
            true
        )
        eventTextArea = findTextAreaInPanel(eventPanel)
        
        // Правая панель: Документация
        val documentationPanel = createInputPanel(
            "📚 Документация",
            "Вставьте сюда текст документации с параметрами...",
            true,
            true
        )
        documentationTextArea = findTextAreaInPanel(documentationPanel)
        
        centerPanel.add(eventPanel)
        centerPanel.add(documentationPanel)
        
        // Панель с кнопками управления
        val controlPanel = JPanel(FlowLayout(FlowLayout.CENTER, 20, 10))
        
        val example1Button = JButton("Пример 1: Покупка")
        example1Button.addActionListener {
            eventTextArea.text = ExampleData.getEventExample(0)
            documentationTextArea.text = ExampleData.getDocumentationExample(0)
            statusLabel.text = "Загружен пример: Покупка"
        }
        
        val example2Button = JButton("Пример 2: Клик")
        example2Button.addActionListener {
            eventTextArea.text = ExampleData.getEventExample(1)
            documentationTextArea.text = ExampleData.getDocumentationExample(1)
            statusLabel.text = "Загружен пример: Клик"
        }
        
        val clearButton = JButton("Очистить")
        clearButton.addActionListener {
            eventTextArea.text = ""
            documentationTextArea.text = ""
            resultTextArea.text = "Здесь будет отображен результат сравнения события с документацией..."
            statusLabel.text = "Поля очищены"
        }
        
        val compareButton = JButton("СРАВНИТЬ")
        compareButton.font = Font("Arial", Font.BOLD, 16)
        compareButton.preferredSize = Dimension(200, 50)
        compareButton.foreground = Color.BLUE
        compareButton.addActionListener(CompareButtonListener())
        
        controlPanel.add(example1Button)
        controlPanel.add(example2Button)
        controlPanel.add(clearButton)
        controlPanel.add(compareButton)
        
        // Область для результатов с увеличенным шрифтом и большей высотой
        val resultPanel = createResultPanel(
            "📈 Результат сравнения",
            "Здесь будет отображен результат сравнения события с документацией...",
            false
        )
        resultTextArea = findTextAreaInPanel(resultPanel)
        resultTextArea.font = Font("Monospaced", Font.PLAIN, 14) // Увеличенный шрифт
        
        // Нижняя панель
        val bottomPanel = JPanel(BorderLayout(10, 10))
        bottomPanel.add(controlPanel, BorderLayout.NORTH)
        bottomPanel.add(resultPanel, BorderLayout.CENTER)
        
        // Панель с информацией (компактная, без инструкции "Быстрый старт")
        val infoPanel = JPanel()
        infoPanel.border = BorderFactory.createTitledBorder("Инфо")
        infoPanel.preferredSize = Dimension(250, 300)
        
        val infoText = """
            РЕЖИМЫ:
            • С API: AI-анализ DeepSeek
            • Без API: локальный анализ
            
            ПРИМЕРЫ:
            • "Пример 1: Покупка"
            • "Пример 2: Клик"
            
            БЕЗОПАСНОСТЬ:
            • Ключ только в памяти
            • Не сохраняется на диск
        """.trimIndent()
        
        val infoTextArea = JTextArea(infoText)
        infoTextArea.font = Font("Arial", Font.PLAIN, 10)
        infoTextArea.isEditable = false
        infoTextArea.background = infoPanel.background
        infoTextArea.lineWrap = true
        infoTextArea.wrapStyleWord = true
        
        val infoScrollPane = JScrollPane(infoTextArea)
        infoScrollPane.border = null
        infoScrollPane.preferredSize = Dimension(240, 280)
        infoPanel.add(infoScrollPane)
        
        // Сборка интерфейса
        mainPanel.add(topPanel, BorderLayout.NORTH)
        mainPanel.add(centerPanel, BorderLayout.CENTER)
        mainPanel.add(bottomPanel, BorderLayout.SOUTH)
        mainPanel.add(infoPanel, BorderLayout.WEST)
        
        frame.contentPane = mainPanel
        frame.setLocationRelativeTo(null) // Центрирование окна
        frame.isVisible = true
    }
    
    private fun createInputPanel(title: String, placeholder: String, editable: Boolean, withBorder: Boolean = true): JPanel {
        val panel = JPanel(BorderLayout(5, 5))
        
        if (withBorder) {
            panel.border = BorderFactory.createTitledBorder(title)
        } else {
            val titleLabel = JLabel(title)
            titleLabel.font = Font("Arial", Font.BOLD, 14)
            panel.add(titleLabel, BorderLayout.NORTH)
        }
        
        val textArea = JTextArea(8, 50) // Уменьшено с 15 до 8 строк (в ~2 раза)
        textArea.text = placeholder
        textArea.lineWrap = true
        textArea.wrapStyleWord = true
        textArea.isEditable = editable
        textArea.font = Font("Monospaced", Font.PLAIN, 12)
        
        val scrollPane = JScrollPane(textArea)
        scrollPane.preferredSize = Dimension(600, 180) // Уменьшено с 350 до 180 (в ~2 раза)
        panel.add(scrollPane, BorderLayout.CENTER)
        
        return panel
    }
    
    inner class CompareButtonListener : ActionListener {
        override fun actionPerformed(e: ActionEvent?) {
            val eventText = eventTextArea.text.trim()
            val documentationText = documentationTextArea.text.trim()
            
            if (eventText.isEmpty() || documentationText.isEmpty()) {
                resultTextArea.text = "Ошибка: Оба поля должны быть заполнены!"
                resultTextArea.foreground = Color.RED
                return
            }
            
            // Показываем сообщение о начале анализа
            resultTextArea.text = "Анализ запущен...\n\n"
            resultTextArea.foreground = Color.BLACK
            
            // Запускаем анализ в отдельном потоке, чтобы не блокировать UI
            Thread {
                try {
                    val analysisResult = analyzeWithDeepSeek(eventText, documentationText)
                    SwingUtilities.invokeLater {
                        resultTextArea.text = analysisResult
                        resultTextArea.foreground = Color.BLACK
                    }
                } catch (ex: Exception) {
                    SwingUtilities.invokeLater {
                        resultTextArea.text = "Ошибка при анализе: ${ex.message}\n\n" +
                                "Проверьте подключение к интернету или попробуйте позже."
                        resultTextArea.foreground = Color.RED
                    }
                }
            }.start()
        }
    }
    
    private fun analyzeWithDeepSeek(eventText: String, documentationText: String): String {
        val apiKey = if (useApiKey) apiKeyField.text.trim() else ""
        val analyzer = DeepSeekAnalyzer(apiKey)
        return analyzer.analyze(eventText, documentationText)
    }
    
    private fun createResultPanel(title: String, placeholder: String, editable: Boolean): JPanel {
        val panel = JPanel(BorderLayout(5, 5))
        
        val titleLabel = JLabel(title)
        titleLabel.font = Font("Arial", Font.BOLD, 14)
        panel.add(titleLabel, BorderLayout.NORTH)
        
        val textArea = JTextArea(20, 50) // Больше строк для результатов
        textArea.text = placeholder
        textArea.lineWrap = true
        textArea.wrapStyleWord = true
        textArea.isEditable = editable
        textArea.font = Font("Monospaced", Font.PLAIN, 14) // Увеличенный шрифт
        
        val scrollPane = JScrollPane(textArea)
        scrollPane.preferredSize = Dimension(600, 450) // Большая высота для результатов
        panel.add(scrollPane, BorderLayout.CENTER)
        
        return panel
    }
    
    private fun findTextAreaInPanel(panel: JPanel): JTextArea {
        // Ищем JScrollPane в панели
        for (component in panel.components) {
            if (component is JScrollPane) {
                val view = component.viewport.view
                if (view is JTextArea) {
                    return view
                }
            }
        }
        throw IllegalStateException("JTextArea не найдена в панели")
    }
}
