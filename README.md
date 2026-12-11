# Calculator API

A Java 17 calculator API built with Gradle. It listens on `127.0.0.1:8080` and requires HTTP Basic authentication.

## Run

Set your own credentials and start the application:

```sh
export CALCULATOR_USERNAME='your-username'
export CALCULATOR_PASSWORD='your-password'
./gradlew run
```

Both variables are required; the username must not contain a colon. Never commit credentials.
HTTP Basic credentials are not encrypted by HTTP. The server listens on localhost by default;
use HTTPS through a properly configured reverse proxy before exposing it to a network.

## Docker

Build the image and pass credentials at runtime:

```sh
docker build -t calculator-api .
docker run --rm -p 127.0.0.1:8080:8080 \
  -e CALCULATOR_USERNAME -e CALCULATOR_PASSWORD calculator-api
```

Export the credentials as shown above before running the container. The image sets
`CALCULATOR_BIND_ADDRESS=0.0.0.0` so Docker can forward requests to the container.
Other containers on the same Docker network may also be able to reach it. Publish
only on localhost as shown, and use an HTTPS reverse proxy for network access.
Outside Docker, `CALCULATOR_BIND_ADDRESS` can be set explicitly if needed.

## Calculate

Send a GET request to `/calculate` with `operation`, `a`, and `b` query parameters.
Operations are `add`, `subtract`, `multiply`, and `divide`. Operands are decimal numbers,
up to 100 characters each, without exponent notation. Division is rounded to 10 decimal
places using half-up rounding. Division by zero and invalid requests return HTTP 400.

```sh
curl -u "$CALCULATOR_USERNAME:$CALCULATOR_PASSWORD" \
  'http://127.0.0.1:8080/calculate?operation=add&a=5&b=3'
```

Response: `{"result":8}`

Run tests with `./gradlew test`.

## Continuous integration

GitHub Actions runs `./gradlew build` on pushes and pull requests using Java 21.
