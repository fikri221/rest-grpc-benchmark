import grpc from 'k6/net/grpc';
import { check } from 'k6';
import { Counter, Rate } from 'k6/metrics';
import { benchmarkOptions } from './benchmark-options.js';

const client = new grpc.Client();

client.load(
    ['../src/main/proto'],
    'product.proto'
);

const requests = new Counter('grpc_large_requests');
const errors = new Rate('grpc_large_errors');

const LIMIT = Number(__ENV.LIMIT || 500);
const GRPC_ADDRESS = __ENV.GRPC_ADDR ||
    '127.0.0.1:9090';

let connected = false;

export const options = {
    ...benchmarkOptions,
    thresholds: {
        checks: ['rate>0.99'],
        grpc_large_errors: ['rate<0.01'],
    },
};

export default function () {
    if (!connected) {
        client.connect(GRPC_ADDRESS, {
            plaintext: true,
            timeout: '10s',
        });

        connected = true;
    }

    const response = client.invoke(
        'project.ProductService/ListProducts',
        { limit: LIMIT },
        { timeout: '10s' }
    );

    requests.add(1);

    const products = response?.message?.products || [];

    const payloadMatches =
        Array.isArray(products) &&
        products.length === LIMIT &&
        String(products[0].id) === '1' &&
        products[0].name === 'MacBook Pro M4';

    const success =
        response &&
        response.status === grpc.StatusOK &&
        payloadMatches;

    errors.add(!success);

    check(response, {
        'gRPC status is OK': r =>
            r && r.status === grpc.StatusOK,
        'gRPC large payload matches': () =>
            payloadMatches,
    });
}
