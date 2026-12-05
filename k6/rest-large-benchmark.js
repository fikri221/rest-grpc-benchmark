import http from 'k6/http';
import { check } from 'k6';
import { Counter, Rate } from 'k6/metrics';
import { benchmarkOptions } from './benchmark-options.js';

const requests = new Counter('rest_large_requests');
const errors = new Rate('rest_large_errors');

const LIMIT = Number(__ENV.LIMIT || 500);
const REST_URL = __ENV.REST_URL ||
    `http://localhost:8080/api/products?limit=${LIMIT}`;

export const options = {
    ...benchmarkOptions,
    thresholds: {
        checks: ['rate>0.99'],
        http_req_failed: ['rate<0.01'],
        rest_large_errors: ['rate<0.01'],
    },
};

export default function () {
    const response = http.get(REST_URL, {
        timeout: '10s',
        tags: {
            name: 'list_products',
        },
    });

    requests.add(1);

    let body = [];

    if (response.status === 200) {
        try {
            body = response.json() || [];
        } catch (_) {
            body = [];
        }
    }

    const payloadMatches =
        Array.isArray(body) &&
        body.length === LIMIT &&
        Number(body[0].id) === 1 &&
        body[0].name === 'MacBook Pro M4';

    const success =
        response.status === 200 && payloadMatches;

    errors.add(!success);

    check(response, {
        'HTTP status is 200': r => r.status === 200,
        'REST large payload matches': () => payloadMatches,
    });
}
