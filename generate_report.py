#!/usr/bin/env python3
"""Генерация отчётного DOCX файла для стажировки ПредПКО."""

from docx import Document
from docx.shared import Pt, Inches, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.oxml import OxmlElement
import os

def set_cyrillic_font(run, name='Calibri', size=None, bold=False, italic=False, color=None):
    """Устанавливает шрифт для кириллических символов."""
    run.font.name = name
    if size:
        run.font.size = Pt(size)
    if bold:
        run.font.bold = True
    if italic:
        run.font.italic = True
    if color:
        run.font.color.rgb = color
    # Явно задаём шрифт для EastAsian (кириллица)
    rPr = run._element.get_or_add_rPr()
    rFonts = rPr.find(qn('w:rFonts'))
    if rFonts is None:
        rFonts = OxmlElement('w:rFonts')
        rPr.insert(0, rFonts)
    rFonts.set(qn('w:eastAsia'), name)
    rFonts.set(qn('w:ascii'), name)
    rFonts.set(qn('w:hAnsi'), name)

def add_styled_heading(doc, text, level, size=16, color=RGBColor(0, 51, 102), alignment=None):
    """Добавляет заголовок с кириллическим шрифтом."""
    heading = doc.add_heading(text, level=level)
    if alignment:
        heading.alignment = alignment
    for run in heading.runs:
        set_cyrillic_font(run, size=size, color=color)
    return heading

def add_styled_paragraph(doc, text, size=12, bold=False, italic=False, color=None, alignment=None):
    """Добавляет параграф с кириллическим шрифтом."""
    p = doc.add_paragraph()
    run = p.add_run(text)
    set_cyrillic_font(run, size=size, bold=bold, italic=italic, color=color)
    if alignment:
        p.alignment = alignment
    return p

def create_report():
    doc = Document()

    # Глобальный стиль с кириллическим шрифтом
    style = doc.styles['Normal']
    font = style.font
    font.name = 'Calibri'
    font.size = Pt(12)
    rPr = style.element.get_or_add_rPr()
    rFonts = rPr.find(qn('w:rFonts'))
    if rFonts is None:
        rFonts = OxmlElement('w:rFonts')
        rPr.insert(0, rFonts)
    rFonts.set(qn('w:eastAsia'), 'Calibri')
    rFonts.set(qn('w:ascii'), 'Calibri')
    rFonts.set(qn('w:hAnsi'), 'Calibri')

    # === СТРАНИЦА 1: Название проекта и состав команды ===

    title = add_styled_heading(doc, 'Анализ пользовательской активности\nв зависимости от геолокации',
                                level=1, size=20, alignment=WD_ALIGN_PARAGRAPH.CENTER)

    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = subtitle.add_run('Проект в рамках стажировки ПредПКО')
    set_cyrillic_font(run, size=14, italic=True, color=RGBColor(100, 100, 100))

    doc.add_paragraph()

    add_styled_heading(doc, 'О проекте', level=2)

    desc_text = (
        'Аналитическая система, которая исследует, как местоположение пользователя '
        'влияет на его активность внутри продукта. Система собирает данные о действиях '
        'пользователей, привязывает их к географическим координатам и выявляет закономерности. '
        'Основная цель — понять, как география влияет на поведение пользователей, чтобы '
        'улучшить продукт, адаптировать его под разные регионы и повысить вовлеченность аудитории.'
    )
    desc = add_styled_paragraph(doc, desc_text, size=12)
    desc.paragraph_format.space_after = Pt(16)

    add_styled_heading(doc, 'Состав команды', level=2)

    # Таблица с командой
    table = doc.add_table(rows=4, cols=2, style='Light Shading Accent 1')

    # Заголовки таблицы
    cell_00 = table.cell(0, 0)
    cell_00.text = ''
    run = cell_00.paragraphs[0].add_run('Участник')
    set_cyrillic_font(run, size=12, bold=True)

    cell_01 = table.cell(0, 1)
    cell_01.text = ''
    run = cell_01.paragraphs[0].add_run('Роль')
    set_cyrillic_font(run, size=12, bold=True)

    team_members = [
        ('Лев Киприянов', 'Backend + Desktop'),
        ('Артём Карпов', 'Frontend + UI'),
        ('Тимур Черемисин', 'Product Manager'),
    ]

    for i, (name, role) in enumerate(team_members, start=1):
        cell_name = table.cell(i, 0)
        cell_name.text = ''
        run = cell_name.paragraphs[0].add_run(name)
        set_cyrillic_font(run, size=12)

        cell_role = table.cell(i, 1)
        cell_role.text = ''
        run = cell_role.paragraphs[0].add_run(role)
        set_cyrillic_font(run, size=12)

    doc.add_paragraph()

    # === СТРАНИЦА 2: Стек технологий ===
    doc.add_page_break()

    add_styled_heading(doc, 'Используемые технологии', level=1, size=20, alignment=WD_ALIGN_PARAGRAPH.CENTER)
    doc.add_paragraph()

    add_styled_heading(doc, 'Язык и среда разработки', level=2)

    lang_items = [
        ('Java 26', 'Основной язык разработки проекта'),
        ('Maven', 'Система сборки и управления зависимостями'),
    ]
    for title_text, desc_text in lang_items:
        p = doc.add_paragraph()
        run = p.add_run(f'{title_text} — ')
        set_cyrillic_font(run, size=12, bold=True)
        run = p.add_run(desc_text)
        set_cyrillic_font(run, size=12)

    add_styled_heading(doc, 'Фреймворки и библиотеки', level=2)

    fw_items = [
        ('JavaFX 23.0.2', 'GUI-фреймворк для создания десктопного приложения с визуализацией данных'),
        ('XChart 3.8.6', 'Библиотека для построения графиков и диаграмм в JavaFX'),
        ('Jackson 2.17.0', 'Библиотека для работы с JSON-данными'),
        ('JUnit 5', 'Фреймворк для модульного тестирования'),
    ]
    for title_text, desc_text in fw_items:
        p = doc.add_paragraph()
        run = p.add_run(f'{title_text} — ')
        set_cyrillic_font(run, size=12, bold=True)
        run = p.add_run(desc_text)
        set_cyrillic_font(run, size=12)

    add_styled_heading(doc, 'Веб-интерфейс и карты', level=2)

    web_items = [
        ('Leaflet 1.9.4', 'JavaScript-библиотека для интерактивных карт с поддержкой маркеров, слоёв и теплокарт'),
        ('Chart.js 4.4.0', 'JavaScript-библиотека для построения графиков и диаграмм в веб-интерфейсе'),
        ('CartoDB Voyager', 'Стиль карт (тайловый сервер) для отображения базовой карты в Leaflet'),
        ('Java HttpServer', 'Встроенный HTTP-сервер Java (com.sun.net.httpserver) для REST API без внешних зависимостей'),
    ]
    for title_text, desc_text in web_items:
        p = doc.add_paragraph()
        run = p.add_run(f'{title_text} — ')
        set_cyrillic_font(run, size=12, bold=True)
        run = p.add_run(desc_text)
        set_cyrillic_font(run, size=12)

    add_styled_heading(doc, 'Планируемые технологии', level=2)

    plan_items = [
        'Spring Boot — фреймворк для создания REST API и веб-приложений',
        'PostgreSQL — база данных для хранения информации о пользователях и их действиях',
        'Docker Compose — для удобного запуска базы данных и сопутствующих сервисов',
    ]
    for item in plan_items:
        p = doc.add_paragraph()
        run = p.add_run(f'• {item}')
        set_cyrillic_font(run, size=12)

    # === СТРАНИЦЫ 3-5: Скриншоты ===
    doc.add_page_break()

    screenshot_path = os.path.join(os.path.dirname(__file__), 'screenshots', 'screenshot1_full.png')

    screenshots = [
        ('Скриншот 1: Главная панель приложения',
         'Основной интерфейс JavaFX-приложения с панелью анализа геолокационной активности пользователей.'),
        ('Скриншот 2: Визуализация данных',
         'Графики и диаграммы, отображающие корреляцию между геолокацией и активностью пользователей.'),
        ('Скриншот 3: Каталог и аналитика',
         'Вкладка Marketplace с каталогом товаров, фильтром сезона, графиком действий по категориям и сезонной выручкой магазинов.'),
    ]

    for idx, (scr_title, scr_desc) in enumerate(screenshots):
        if idx > 0:
            doc.add_page_break()

        add_styled_heading(doc, scr_title, level=2, alignment=WD_ALIGN_PARAGRAPH.CENTER)

        desc_p = add_styled_paragraph(doc, scr_desc, size=12, italic=True, alignment=WD_ALIGN_PARAGRAPH.CENTER)

        if os.path.exists(screenshot_path):
            doc.add_picture(screenshot_path, width=Inches(6.5))
            print(f'  Добавлен скриншот на страницу {idx + 3}: {screenshot_path}')
        else:
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            run = p.add_run('[Скриншот не найден: screenshots/screenshot1_full.png]')
            set_cyrillic_font(run, size=12, color=RGBColor(200, 0, 0))

    # Сохраняем документ
    output_path = os.path.join(os.path.dirname(__file__), 'отчёт_стажировка_ПредПКО.docx')
    doc.save(output_path)
    print(f'Документ сохранён: {output_path}')
    print(f'Размер файла: {os.path.getsize(output_path)} байт')
    return output_path

if __name__ == '__main__':
    create_report()
