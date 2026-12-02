#!/bin/sh
# Chamado pelo GitHub Actions: a chave de deploy em ~/.ssh/authorized_keys so pode rodar este script (command=).
# Fica em ~/trainingapp/ na VM, ao lado do compose.prod.yaml; como ele, nao vai sozinho: copie a mao (README, "Deploy").
# Baixa a imagem nova e recria so o app. Se o pull falhar, nada muda; se o app novo nao responder em 3 min,
# volta para a imagem anterior e sai com erro (a esteira fica vermelha).
set -e
cd "$(dirname "$0")"
compose() { docker compose -f compose.prod.yaml "$@"; }

responde() {
	# A imagem do app (JRE) nao tem curl/wget; o Caddy (Alpine) tem e enxerga o app pela rede do compose.
	compose exec -T caddy wget -qO /dev/null -T 5 http://app:8080/api/auth/config 2>/dev/null
}

esperar() {
	i=0
	while [ $i -lt 36 ]; do
		responde && return 0
		i=$((i + 1))
		sleep 5
	done
	return 1
}

conteiner=$(compose ps -q app)
if [ -n "$conteiner" ]; then
	nome=$(docker inspect -f '{{.Config.Image}}' "$conteiner")
	anterior=$(docker inspect -f '{{.Image}}' "$conteiner")
fi

compose pull app
compose up -d --no-build app

if esperar; then
	docker image prune -f
	echo "App no ar."
	exit 0
fi

echo "O app novo nao respondeu em 3 minutos." >&2
if [ -n "$anterior" ]; then
	echo "Voltando para a imagem anterior ($anterior)." >&2
	docker tag "$anterior" "$nome"
	compose up -d --no-build app
	esperar && echo "Imagem anterior no ar." >&2 || echo "A imagem anterior tambem nao respondeu." >&2
fi
exit 1
