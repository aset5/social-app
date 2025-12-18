# infra
* Инфраструктурная директория
* Запускает инфраструктурные сервисы для локальной разработки

## Сервисы

- **PostgreSQL** (порт 5432) - основная база данных
- **Redis** (порт 6379) - кэширование
- **RabbitMQ** (порты 5672, 15672) - очереди сообщений
- **MinIO** (порты 9000, 9001) - объектное хранилище
- **Keycloak** (порт 9090) - сервер аутентификации и авторизации

## Запуск

```bash
docker-compose up -d
```

## Keycloak

После запуска Keycloak будет доступен по адресу:
- **Admin Console**: http://localhost:9090
- **Учетные данные администратора**:
  - Username: `admin`
  - Password: `admin`

### Первоначальная настройка Keycloak

1. Войдите в Admin Console
2. Создайте новый Realm (например, `your-realm`)
3. Создайте Client для Admin API:
   - Client ID: `admin-cli`
   - Client authentication: **ON**
   - Скопируйте Client Secret
4. Назначьте Service Account роль `manage-users` или `admin`
5. Обновите `application.yml` в `user-service` с вашими настройками
