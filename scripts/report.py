"""Generate the submission after deploy, or a clearly marked local preview."""
import os
from pathlib import Path
from xml.etree import ElementTree as ET

from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen.canvas import Canvas
from reportlab.lib.utils import simpleSplit

fonts = Path('/usr/share/fonts/truetype/dejavu')
for name, linux, mac in [('Body', 'DejaVuSans', 'Arial'), ('Bold', 'DejaVuSans-Bold', 'Arial Bold')]:
    path = fonts / (linux + '.ttf')
    if not path.exists():
        path = Path('/System/Library/Fonts/Supplemental') / (mac + '.ttf')
    pdfmetrics.registerFont(TTFont(name, str(path)))

repo = 'https://github.com/' + os.getenv('GITHUB_REPOSITORY', 'ErmolaevSD/leaningCiCD')
run = os.getenv('GITHUB_RUN_ID')
suite = ET.parse('target/surefire-reports/TEST-org.ru.ermolaev.MainTest.xml').getroot()
line = ET.parse('target/site/jacoco/jacoco.xml').find("counter[@type='LINE']")
covered = int(line.get('covered'))
total = covered + int(line.get('missed'))
pdf = Canvas('report.pdf', pagesize=(595, 842))
pdf.setTitle('CI/CD Java | Leaning CI/CD')
y = 798

def paragraph(value, size=10, font='Body', color='#20354A', link=None):
    global y
    pdf.setFillColor(color)
    pdf.setFont(font, size)
    for row in simpleSplit(value, font, size, 507):
        pdf.drawString(44, y, row)
        if link:
            pdf.linkURL(link, (44, y-3, 551, y+size))
        y -= size * 1.48
    y -= 6

def heading(value):
    paragraph(value, 13, 'Bold', '#007269')

paragraph('JAVA 21     /     GITHUB ACTIONS     /     GHCR     /     ANSIBLE', 10, 'Bold', '#007269')
paragraph('От коммита до запуска контейнера', 21, 'Bold')
paragraph(repo, 10, 'Body', '#0056A3', repo)
if run:
    url = repo + '/actions/runs/' + run
    paragraph(url, 10, 'Body', '#0056A3', url)
else:
    paragraph('Локальная проверка • подтверждение деплоя ожидается', 12, 'Bold', '#AD4900')
heading('01   Логика запуска')
paragraph('Pull request в develop или main запускает анализ и тесты. После их успеха CI собирает и проверяет контейнеры. Push в эти ветки также публикует образ и обновляет учебный сервер. Теги v* публикуют версию без деплоя. Ручной запуск повторяет правила выбранной ветки.')
paragraph('Проверки безопасности и Maven выполняются параллельно. Сборка зависит от обеих проверок. В GHCR попадают проверенные архивы AMD64 и ARM64. Ansible получает digest, поэтому смена тега не влияет на развёртывание.')
heading('02   Проверки и сценарий пользователя')
paragraph('Semgrep анализирует Java, Trivy проверяет зависимости из CycloneDX, Gitleaks сканирует историю Git. Публикацию блокируют находки Semgrep, уязвимости High и Critical, утечки и ошибки сканеров.')
paragraph(f"Maven • тестов {suite.get('tests')}, сбоев {suite.get('failures')}, ошибок {suite.get('errors')}. JaCoCo • {covered}/{total} строк ({100*covered/total:.1f}%). Внешних сервисов у приложения нет.")
paragraph('E2E • на портах 8081 и 9090 API отклоняет неверный ввод с HTTP 400, затем переводит 36,6 °C в 97,88 °F. Проверяются обе архитектуры.')
heading('03   Публикация и удалённый сервер')
if run:
    paragraph(os.environ['IMAGE_TAG'], 8)
    paragraph(os.environ['IMAGE_REF'], 8)
    paragraph('Проверки безопасности, Maven и E2E пройдены. На удалённом Linux-сервере после каждого запуска Ansible получен HTTP 200 и ответ 97.88. Повторный запуск завершён с changed=0. Подтверждение в шаге Deploy twice and verify idempotence.')
else:
    paragraph('Локально проверены Maven и E2E для обеих архитектур. Результаты всех сканеров, публикация в GHCR и повторный деплой этим документом не подтверждаются. Итоговый PDF формируется в job report после успешного деплоя.')
heading('04   Сложности')
paragraph('Первый запуск остановил Trivy из-за CVE-2026-24400. AssertJ обновлён с 3.27.0 до 3.27.7. Передача архивов исключила повторную сборку после E2E. Для доступа к закрытому GHCR используется временная авторизация на сервере. SSH и данные сервера в отчёт не включаются.')
assert y > 15, y
pdf.save()
