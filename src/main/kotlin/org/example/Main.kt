package org.example

import javax.swing.*
import java.awt.*
import java.awt.event.ActionEvent
import java.awt.event.ActionListener
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import com.formdev.flatlaf.FlatDarkLaf
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.text.JTextComponent
import javax.swing.text.SimpleAttributeSet
import javax.swing.text.StyleConstants

private val ERROR_COLOR = Color(0xFF6B6B)

fun main() {
    FlatDarkLaf.setup()
    SwingUtilities.invokeLater {
        AnalyticsComparisonApp().createAndShowGUI()
    }
}

class AnalyticsComparisonApp {
    private lateinit var eventTextArea: JTextArea
    private lateinit var documentationTextArea: DocumentationPane
    private lateinit var resultTextArea: JTextArea
    private lateinit var statusLabel: JLabel
    private lateinit var apiKeyField: JTextField
    private lateinit var sheetUrlField: JTextField
    private lateinit var expandAllButton: JButton
    private lateinit var inputSplitPane: JSplitPane
    private lateinit var inputsPanel: JPanel
    private var useApiKey = false
    /** Ключ, сохранённый в Keychain (чтобы не перезаписывать его при каждом сравнении). */
    @Volatile private var savedApiKey = ""
    
    fun createAndShowGUI() {
        // Создание главного окна
        val frame = JFrame("Аналитика: Сравнение событий с документацией")
        frame.defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        frame.setSize(1400, 900)
        frame.extendedState = JFrame.MAXIMIZED_BOTH
        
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
        statusLabel.foreground = UIManager.getColor("Label.disabledForeground")
        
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
        
        // Подставляем последний сохранённый ключ и сразу включаем API режим
        savedApiKey = ApiKeyStore.load()
        if (savedApiKey.isNotEmpty()) {
            apiKeyField.text = savedApiKey
            useApiCheckbox.isSelected = true
            useApiKey = true
        }

        apiKeyPanel.add(apiKeyLabel)
        apiKeyPanel.add(apiKeyField)
        apiKeyPanel.add(useApiCheckbox)
        
        // Панель для ссылки на Google Таблицу с документацией
        val sheetPanel = JPanel(BorderLayout(5, 5))
        val sheetLabel = JLabel("🔗 Ссылка на доку (Google Таблица):")
        sheetUrlField = JTextField(DEFAULT_SHEET_URL)
        sheetUrlField.putClientProperty("JTextField.placeholderText", "Вставьте ссылку на Google Таблицу с документацией")
        sheetUrlField.putClientProperty("JTextField.showClearButton", true)
        sheetUrlField.toolTipText = "Ссылка на Google Таблицу (доступ «всем, у кого есть ссылка»). " +
                "Если заполнена, документация по событию берётся из таблицы автоматически."
        val loadDocButton = JButton("Загрузить доку")
        loadDocButton.addActionListener {
            val eventText = eventTextArea.text.trim()
            statusLabel.text = "Загрузка документации из Google Таблицы..."
            Thread {
                val message = try {
                    loadDocumentationFromSheet(eventText)
                } catch (ex: Exception) {
                    "Ошибка загрузки таблицы: ${ex.message}"
                }
                SwingUtilities.invokeLater { statusLabel.text = message }
            }.start()
        }
        sheetPanel.add(sheetLabel, BorderLayout.WEST)
        sheetPanel.add(sheetUrlField, BorderLayout.CENTER)
        expandAllButton = JButton("Развернуть все")
        expandAllButton.isEnabled = false
        expandAllButton.toolTipText = "Развернуть или свернуть описания всех параметров"
        expandAllButton.addActionListener {
            documentationTextArea.setAllExpanded(documentationTextArea.hasCollapsed)
        }
        val sheetButtons = JPanel(FlowLayout(FlowLayout.RIGHT, 5, 0))
        sheetButtons.add(expandAllButton)
        sheetButtons.add(loadDocButton)
        sheetPanel.add(sheetButtons, BorderLayout.EAST)
        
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
        eventTextArea = findTextAreaInPanel(eventPanel) as JTextArea
        
        // Правая панель: Документация
        val documentationPanel = createInputPanel(
            "📚 Документация",
            "Вставьте сюда текст документации с параметрами...",
            true,
            true,
            styled = true
        )
        documentationTextArea = findTextAreaInPanel(documentationPanel) as DocumentationPane
        documentationPanel.add(sheetPanel, BorderLayout.NORTH)
        
        centerPanel.add(eventPanel)
        centerPanel.add(documentationPanel)
        inputsPanel = centerPanel
        
        // Поле документации подстраивается по высоте под текст, кнопка «Развернуть/Свернуть все» — под его состояние
        documentationTextArea.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = onDocumentationChanged()
            override fun removeUpdate(e: DocumentEvent?) = onDocumentationChanged()
            override fun changedUpdate(e: DocumentEvent?) {}
        })
        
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
        compareButton.putClientProperty("JButton.buttonType", "default")
        compareButton.isDefaultCapable = true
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
        resultTextArea = findTextAreaInPanel(resultPanel) as JTextArea
        resultTextArea.font = Font("Monospaced", Font.PLAIN, 14) // Увеличенный шрифт
        
        // Нижняя панель
        val bottomPanel = JPanel(BorderLayout(10, 10))
        bottomPanel.add(controlPanel, BorderLayout.NORTH)
        bottomPanel.add(resultPanel, BorderLayout.CENTER)
        
        // Панель с информацией (компактная, без инструкции "Быстрый старт")
        val infoPanel = JPanel(BorderLayout())
        infoPanel.border = BorderFactory.createTitledBorder("Инфо")
        infoPanel.preferredSize = Dimension(270, 300)
        
        val infoText = """
            КАК ПОЛЬЗОВАТЬСЯ:
            1. Вставьте событие (JSON или текст) — в нём должно быть название, например cart_cartScreen_view
            2. Нажмите «СРАВНИТЬ»
            
            ДОКУМЕНТАЦИЯ:
            • Если указана ссылка на Google Таблицу, дока по событию подставится из неё автоматически — поиск по всем листам
            • Ищется значение поля event_name, остальные поля (source_click и т.п.) не учитываются
            • Описания параметров (тип, пример) берутся с листов «Параметры …»
            • «Загрузить доку» — только подставить доку, без сравнения
            • Шаблоны вида {view|click}, {page} учитываются
            • Таблица должна быть открыта «всем, у кого есть ссылка»
            • Очистите ссылку, чтобы вставить доку вручную
            
            РЕЖИМЫ АНАЛИЗА:
            • С API: AI-анализ DeepSeek (галочка «Использовать API»)
            • Без API: локальный анализ
            
            ПРИМЕРЫ:
            • «Пример 1» и «Пример 2» — демо-события, их нет в таблице: для них очистите ссылку
            
            ИНТЕРФЕЙС:
            • Поле доки растягивается под текст
            • Описания параметров свёрнуты: клик по ▶ раскрывает, «Развернуть все» — все сразу
            • Разделитель над кнопками можно двигать мышью
            
            БЕЗОПАСНОСТЬ:
            • Последний API ключ сохраняется в связке ключей macOS (Keychain) и подставляется при запуске
        """.trimIndent()
        
        val infoTextArea = JTextArea(infoText)
        infoTextArea.font = Font("Arial", Font.PLAIN, 12)
        infoTextArea.isEditable = false
        infoTextArea.background = infoPanel.background
        infoTextArea.lineWrap = true
        infoTextArea.wrapStyleWord = true
        
        val infoScrollPane = JScrollPane(infoTextArea)
        infoScrollPane.border = null
        infoPanel.add(infoScrollPane, BorderLayout.CENTER)
        
        // Сборка интерфейса
        mainPanel.add(topPanel, BorderLayout.NORTH)
        // Разделитель между полями ввода и результатом (можно двигать мышью)
        inputSplitPane = JSplitPane(JSplitPane.VERTICAL_SPLIT, centerPanel, bottomPanel)
        inputSplitPane.resizeWeight = 0.4
        inputSplitPane.isContinuousLayout = true
        inputSplitPane.border = null
        mainPanel.add(inputSplitPane, BorderLayout.CENTER)
        mainPanel.add(infoPanel, BorderLayout.WEST)
        
        frame.contentPane = mainPanel
        frame.setLocationRelativeTo(null) // Центрирование окна
        frame.isVisible = true
    }
    
    private fun createInputPanel(
        title: String,
        placeholder: String,
        editable: Boolean,
        withBorder: Boolean = true,
        styled: Boolean = false
    ): JPanel {
        val panel = JPanel(BorderLayout(5, 5))
        
        if (withBorder) {
            panel.border = BorderFactory.createTitledBorder(title)
        } else {
            val titleLabel = JLabel(title)
            titleLabel.font = Font("Arial", Font.BOLD, 14)
            panel.add(titleLabel, BorderLayout.NORTH)
        }
        
        // Подсказка рисуется поверх пустого поля и не является его текстом
        val textArea: JTextComponent = if (styled) {
            DocumentationPane(placeholder)
        } else {
            PlaceholderTextArea(placeholder, 8, 50).apply {
                lineWrap = true
                wrapStyleWord = true
            }
        }
        textArea.isEditable = editable
        textArea.font = Font("Monospaced", Font.PLAIN, 12)
        
        val scrollPane = JScrollPane(textArea)
        scrollPane.preferredSize = Dimension(600, 180)
        scrollPane.minimumSize = Dimension(200, 100)
        panel.add(scrollPane, BorderLayout.CENTER)
        
        return panel
    }
    
    inner class CompareButtonListener : ActionListener {
        override fun actionPerformed(e: ActionEvent?) {
            val eventText = eventTextArea.text.trim()
            val useSheet = sheetUrlField.text.isNotBlank()
            
            if (eventText.isEmpty() || (!useSheet && documentationTextArea.fullText.isBlank())) {
                resultTextArea.text = "Ошибка: заполните событие и документацию (или укажите ссылку на Google Таблицу)!"
                resultTextArea.foreground = ERROR_COLOR
                return
            }
            
            // Показываем сообщение о начале анализа
            resultTextArea.text = if (useSheet) "Загрузка документации из Google Таблицы...\n\n" else "Анализ запущен...\n\n"
            resultTextArea.foreground = UIManager.getColor("TextArea.foreground")
            
            // Запускаем анализ в отдельном потоке, чтобы не блокировать UI
            Thread {
                try {
                    if (useSheet) {
                        val message = loadDocumentationFromSheet(eventText)
                        SwingUtilities.invokeLater {
                            statusLabel.text = message
                            resultTextArea.text = "Анализ запущен...\n\n"
                        }
                    }
                    val documentationText = runOnEdtAndGet { documentationTextArea.fullText.trim() }
                    if (documentationText.isEmpty()) {
                        throw IllegalStateException("документация не найдена")
                    }
                    val analysisResult = analyzeWithDeepSeek(eventText, documentationText)
                    SwingUtilities.invokeLater {
                        resultTextArea.text = analysisResult
                        resultTextArea.foreground = UIManager.getColor("TextArea.foreground")
                    }
                } catch (ex: Exception) {
                    SwingUtilities.invokeLater {
                        resultTextArea.text = "Ошибка при анализе: ${ex.message}\n\n" +
                                "Проверьте подключение к интернету или попробуйте позже."
                        resultTextArea.foreground = ERROR_COLOR
                    }
                }
            }.start()
        }
    }
    
    /**
     * Загружает таблицу, находит строки по событиям из текста и подставляет их в поле документации.
     * Вызывается из фонового потока. Возвращает сообщение для строки статуса.
     */
    private fun loadDocumentationFromSheet(eventText: String): String {
        val sheet = GoogleSheetDocs(runOnEdtAndGet { sheetUrlField.text.trim() })
        val data = sheet.load()
        val matches = sheet.findMatches(eventText, data.rows)
        if (matches.isEmpty()) {
            throw IllegalStateException(
                "Событие не найдено ни на одном листе таблицы (просмотрено строк: ${data.rows.size}). " +
                        "Проверьте, что в событии есть название (например cart_cartScreen_view)."
            )
        }
        val documentation = listOf(
            sheet.formatDocumentation(matches),
            sheet.formatParameters(eventText, matches, data.params)
        ).filter { it.isNotEmpty() }.joinToString("\n\n")
        SwingUtilities.invokeAndWait { documentationTextArea.setDocumentation(documentation) }
        return "Документация из таблицы: найдено строк — ${matches.size} " +
                "(${matches.joinToString { "${it.eventName} — лист «${it.row.sheetName}»" }})"
    }
    
    private fun onDocumentationChanged() {
        fitDocumentationHeight()
        SwingUtilities.invokeLater {
            expandAllButton.isEnabled = documentationTextArea.hasParams
            expandAllButton.text = if (documentationTextArea.hasCollapsed || !documentationTextArea.hasParams) "Развернуть все" else "Свернуть все"
        }
    }

    /** Сдвигает разделитель так, чтобы весь текст документации помещался без прокрутки (но не больше половины высоты — результату остаётся не меньше половины). */
    private fun fitDocumentationHeight() {
        SwingUtilities.invokeLater {
            val scrollPane = SwingUtilities.getAncestorOfClass(JScrollPane::class.java, documentationTextArea) as? JScrollPane
                ?: return@invokeLater
            if (inputSplitPane.height == 0) return@invokeLater
            val textBounds = documentationTextArea.modelToView2D(documentationTextArea.document.length) ?: return@invokeLater
            val textHeight = textBounds.maxY.toInt() + documentationTextArea.insets.bottom + 4
            val overhead = inputsPanel.height - scrollPane.viewport.height
            val maxHeight = inputSplitPane.height / 2
            inputSplitPane.dividerLocation = (textHeight + overhead).coerceIn(150, maxHeight)
        }
    }
    
    private fun <T> runOnEdtAndGet(block: () -> T): T {
        if (SwingUtilities.isEventDispatchThread()) return block()
        var result: T? = null
        SwingUtilities.invokeAndWait { result = block() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }
    
    private fun analyzeWithDeepSeek(eventText: String, documentationText: String): String {
        val apiKey = if (useApiKey) apiKeyField.text.trim() else ""
        if (apiKey.isNotEmpty() && apiKey != savedApiKey) {
            ApiKeyStore.save(apiKey)
            savedApiKey = apiKey
        }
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
        scrollPane.minimumSize = Dimension(200, 120)
        panel.add(scrollPane, BorderLayout.CENTER)
        
        return panel
    }
    
    private fun findTextAreaInPanel(panel: JPanel): JTextComponent {
        // Ищем JScrollPane в панели
        for (component in panel.components) {
            if (component is JScrollPane) {
                val view = component.viewport.view
                if (view is JTextComponent) {
                    return view
                }
            }
        }
        throw IllegalStateException("JTextArea не найдена в панели")
    }
}

private const val DEFAULT_SHEET_URL =
    "https://docs.google.com/spreadsheets/d/1p-YSRcvP7gYkjVFgfPXo2ZQ2SKDR_RV90RyQcrtDIfw/edit?gid=1473965084#gid=1473965084"

/** Текстовая область с серой подсказкой, которая видна только пока поле пустое. */
private class PlaceholderTextArea(private val placeholder: String, rows: Int, columns: Int) : JTextArea(rows, columns) {
    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        paintPlaceholder(this, placeholder, g)
    }
}

private fun paintPlaceholder(component: JTextComponent, placeholder: String, g: Graphics) {
    if (component.document.length > 0) return
    val g2 = g.create() as Graphics2D
    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g2.color = UIManager.getColor("TextField.placeholderForeground") ?: Color.GRAY
    g2.font = component.font
    g2.drawString(placeholder, component.insets.left, component.insets.top + g2.fontMetrics.ascent)
    g2.dispose()
}

/**
 * Поле документации: названия параметров, подписи («Событие:», «Лист:» …) и заголовки разделов
 * выделяются жирным. Описания параметров из словарей свёрнуты: «▶ name [лист]» — клик по стрелке
 * или названию разворачивает «▼ name [лист] — описание». В AI уходит [fullText] со всеми описаниями.
 */
private class DocumentationPane(private val placeholder: String) : JTextPane() {
    private val boldPatterns = listOf(
        Regex("""^=== .* ===$""", RegexOption.MULTILINE),
        Regex("""^(?:Событие|Лист|Отметка реализации в таблице|Параметры \(attributes\)|Нет в словарях):""", RegexOption.MULTILINE),
        Regex("""^(?:[$COLLAPSED$EXPANDED] )?[A-Za-z][A-Za-z0-9_]*(?= \[)""", RegexOption.MULTILINE)
    )

    /** Описания свёрнутых параметров по заголовку «name [лист]». */
    private val descriptions = mutableMapOf<String, String>()

    /** Текст документации с развёрнутыми описаниями параметров и без стрелок. */
    val fullText: String
        get() = text.lines().joinToString("\n") { line ->
            when {
                line.startsWith("$COLLAPSED ") -> {
                    val header = line.removePrefix("$COLLAPSED ")
                    descriptions[header]?.let { "$header — $it" } ?: header
                }
                line.startsWith("$EXPANDED ") -> line.removePrefix("$EXPANDED ")
                else -> line
            }
        }

    init {
        document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = scheduleHighlight()
            override fun removeUpdate(e: DocumentEvent?) = scheduleHighlight()
            override fun changedUpdate(e: DocumentEvent?) {}
        })
        val mouse = object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (SwingUtilities.isLeftMouseButton(e)) toggleableLineAt(e)?.let { toggle(it) }
            }

            override fun mouseMoved(e: MouseEvent) {
                cursor = Cursor.getPredefinedCursor(if (toggleableLineAt(e) != null) Cursor.HAND_CURSOR else Cursor.TEXT_CURSOR)
            }
        }
        addMouseListener(mouse)
        addMouseMotionListener(mouse)
    }

    /** Подставляет документацию, сворачивая описания параметров. */
    fun setDocumentation(documentation: String) {
        descriptions.clear()
        text = documentation.lines().joinToString("\n") { line ->
            val match = paramLine.matchEntire(line) ?: return@joinToString line
            val header = match.groupValues[1]
            descriptions[header] = match.groupValues[2]
            "$COLLAPSED $header"
        }
        caretPosition = 0
    }

    /** Есть ли в тексте параметры со стрелками. */
    val hasParams: Boolean
        get() = text.lines().any { it.startsWith("$COLLAPSED ") || it.startsWith("$EXPANDED ") }

    /** Есть ли свёрнутые параметры. */
    val hasCollapsed: Boolean
        get() = text.lines().any { it.startsWith("$COLLAPSED ") }

    /** Разворачивает или сворачивает описания всех параметров (правки описаний сохраняются). */
    fun setAllExpanded(expanded: Boolean) {
        if (!expanded) {
            setDocumentation(fullText)
            return
        }
        text = text.lines().joinToString("\n") { line ->
            val header = line.takeIf { it.startsWith("$COLLAPSED ") }?.drop(2) ?: return@joinToString line
            descriptions[header]?.let { "$EXPANDED $header — $it" } ?: line
        }
        caretPosition = 0
    }

    /** Начало строки параметра со стрелкой, если клик пришёлся на стрелку или название. */
    private fun toggleableLineAt(e: MouseEvent): Int? {
        val pos = viewToModel2D(e.point)
        if (pos < 0) return null
        val text = document.getText(0, document.length)
        val start = text.lastIndexOf('\n', pos - 1) + 1
        val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
        val line = text.substring(start, end)
        if (line.isEmpty() || (line[0] != COLLAPSED && line[0] != EXPANDED)) return null
        // viewToModel2D возвращает ближайшую позицию, даже если клик справа от текста или ниже него
        val lineBounds = modelToView2D(start) ?: return null
        if (e.y < lineBounds.minY || e.y > lineBounds.maxY) return null
        val headerEnd = line.indexOf(']').takeIf { it > 0 } ?: line.length
        return if (pos - start <= headerEnd) start else null
    }

    private fun toggle(lineStart: Int) {
        val text = document.getText(0, document.length)
        val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
        val line = text.substring(lineStart, lineEnd)
        val replacement = if (line[0] == COLLAPSED) {
            val header = line.drop(2)
            descriptions[header]?.let { "$EXPANDED $header — $it" } ?: return
        } else {
            val match = paramLine.matchEntire(line.drop(2)) ?: return
            descriptions[match.groupValues[1]] = match.groupValues[2] // сохраняем правки описания
            "$COLLAPSED ${match.groupValues[1]}"
        }
        document.remove(lineStart, line.length)
        document.insertString(lineStart, replacement, null)
        caretPosition = lineStart
    }

    private companion object {
        const val COLLAPSED = '▶'
        const val EXPANDED = '▼'
        val paramLine = Regex("""([A-Za-z][A-Za-z0-9_]* \[[^\]\n]*\]) — (.*)""")
    }

    private fun scheduleHighlight() = SwingUtilities.invokeLater { highlight() }

    private fun highlight() {
        val doc = styledDocument
        val text = doc.getText(0, doc.length)
        val plain = SimpleAttributeSet().apply { StyleConstants.setBold(this, false) }
        val bold = SimpleAttributeSet().apply { StyleConstants.setBold(this, true) }
        doc.setCharacterAttributes(0, doc.length, plain, false)
        for (pattern in boldPatterns) {
            pattern.findAll(text).forEach { doc.setCharacterAttributes(it.range.first, it.value.length, bold, false) }
        }
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        paintPlaceholder(this, placeholder, g)
    }
}
