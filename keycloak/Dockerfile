FROM quay.io/keycloak/keycloak:26.4 AS builder

ENV KC_DB=postgres
ENV KC_CACHE=local

COPY ./piedrazul-realm.json /opt/keycloak/data/import/piedrazul-realm.json

ENV KC_CACHE=local
RUN /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.4
COPY --from=builder /opt/keycloak/ /opt/keycloak/

ENTRYPOINT ["/opt/keycloak/bin/kc.sh", "start", "--optimized", "--import-realm"]