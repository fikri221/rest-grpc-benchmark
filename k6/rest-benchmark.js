
import http from 'k6/http';
import { check } from 'k6';
import { Counter, Rate } from 'k6/metrics';
import { benchmarkOptions } from './benchmark-options.js';

const requests = new Counter('rest_requests');
const errors = new Rate('rest_errors');

const REST_URL = __ENV.REST_URL ||
    'http://localhost:8080/api/products/1';

export const options = {
    ...benchmarkOptions,
    thresholds: {
        checks: ['rate>0.99'],
        http_req_failed: ['rate<0.01'],
        rest_errors: ['rate<0.01'],
    },
};

export default function () {
    const response = http.get(REST_URL, {
        timeout: '5s',
        tags: {
            name: 'get_product',
        },
    });

    requests.add(1);

    let body = {};

    if (response.status === 200) {
        try {
            body = response.json() || {};
        } catch (_) {
            body = {};
        }
    }

    const payloadMatches =
        Number(body.id) === 1 &&
        body.name === 'MacBook Pro M4' &&
        body.category === 'Electronics' &&
        Number(body.price) === 25000000 &&
        Number(body.stock) === 10;

    const success =
        response.status === 200 && payloadMatches;

    errors.add(!success);

    check(response, {
        'HTTP status is 200': r => r.status === 200,
        'REST payload matches': () => payloadMatches,
    });
}
