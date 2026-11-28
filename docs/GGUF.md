# GGUF (экспериментально)

Исходник: https://github.com/ggml-org/llama.cpp . API адаптера основан на examples/simple и examples/simple-chat из commit 115deee8ecfbbacb1ab8a6137b62aac1f2f0724d.

```bash
git clone https://github.com/ggml-org/llama.cpp.git app/src/main/cpp/llama.cpp
git -C app/src/main/cpp/llama.cpp checkout --detach 115deee8ecfbbacb1ab8a6137b62aac1f2f0724d
gradle -PamenGguf=true :app:assembleDebug
# для обоих движков (после сборки libtdjson.so):
gradle -PamenGguf=true -PamenTdlib=true :app:assembleDebug
```

Android NDK r28c, CMake 3.22.1; ARM64. Проверить 16-КБ выравнивание всех .so, ABI, сборку, запуск и лицензии. В каталоге указаны опубликованные GGUF файлы, не проверенные на устройстве. Движок CPU-only, не более 4 потоков и 128 выходных токенов, отдельный контекст каждого запроса. Поддерживаются только модели с подходящим встроенным шаблоном, не encoder-decoder. Не запускать произвольные непроверенные файлы: проверка magic не гарантирует безопасность или совместимость. SHA-256 по доверенному источнику рекомендуется. Сборка и генерация не проверены.
