# README

## Leaning CI/CD — Docker образ

### Registry и тег

- **Registry:** GitHub Container Registry (GHCR) — `ghcr.io`
- **Образ:** `ghcr.io/ermolaevsd/leaningcicd`



### Скачивание образа

```bash
docker pull ghcr.io/ermolaevsd/leaningcicd:sha-b5639f7
docker pull ghcr.io/ermolaevsd/leaningcicd:latest
```

### Запуск контейнера

```bash
docker run --rm ghcr.io/ermolaevsd/leaningcicd:sha-b5639f7
docker run --rm ghcr.io/ermolaevsd/leaningcicd:latest
```

Флаг `--rm` автоматически удаляет контейнер после завершения работы.

### Успешный запуск job

После выполнения команды `docker run` job завершается успешно (exit code 0). Пример вывода:

```
$ docker run --rm ghcr.io/ermolaevsd/leaningcicd:sha-b5639f7
Приложение успешно запущено!
```

### Как формируются теги

В workflow используется `docker/metadata-action@v5` со следующими правилами:

```yaml
- name: Docker metadata tag
  id: meta
  uses: docker/metadata-action@v5
  with:
    images: ghcr.io/${{ github.repository }}
    tags: |
      type=semver,pattern={{version}}
      type=semver,pattern={{major}}.{{minor}}
      type=sha
      type=raw,value=latest
```

- `type=semver,pattern={{version}}` — полная версия (например, `1.2.3`) при наличии тега semver
- `type=semver,pattern={{major}}.{{minor}}` — мажорная и минорная версия (например, `1.2`)
- `type=sha` — тег по短кому SHA коммита (в данном случае `sha-eb6084e`)
- `type=raw,value=latest` — тег `latest`
- <img width="800" height="744" alt="Снимок экрана — 2026-12-14 в 21 58 55" src="https://github.com/user-attachments/assets/265dcb13-0c25-489e-a4b0-22eb5f6405a0" />
  

### Отработка jobs 
<img width="1705" height="925" alt="Снимок экрана — 2026-12-14 в 22 03 32" src="https://github.com/user-attachments/assets/62f6c7f0-7d38-4159-b2c4-7378cea71bb4" />

### Проверка

```bash
docker images | grep leaningcicd
docker run --rm ghcr.io/ermolaevsd/leaningcicd:sha-b5639f7
```

---
