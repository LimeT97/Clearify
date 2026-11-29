#!/bin/sh
set -eu
sed -i 's/client_max_body_size 64k;/client_max_body_size 11m;/' /etc/nginx/conf.d/default.conf
nginx -t
exec nginx -g 'daemon off;'
