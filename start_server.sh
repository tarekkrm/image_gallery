#!/bin/bash

ssh -N -f cremi -L 5432:pgsql:5432 2
export $(grep -v '^#' .env | xargs -d '\n')
mvn clean install
mvn --projects backend spring-boot:run


