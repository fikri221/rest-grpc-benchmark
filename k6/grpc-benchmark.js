
import grpc from 'k6/net/grpc';
import { check } from 'k6';
import { Counter, Rate } from 'k6/metrics';
import { benchmarkOptions } from './benchmark-options.js';

const client = new grpc.Client();

client.load(
    ['../src/main/proto'],
    'product.proto'
);

const requests = new Counter('grpc_requests');
const errors = new Rate('grpc_errors');

const GRPC_ADDRESS = __ENV.GRPC_ADDR ||
    '127.0.0.1:9090';

let connected = false;

export const options = {
    ...benchmarkOptions,
    thresholds: {
        checks: ['rate>0.99'],
        grpc_errors: ['rate<0.01'],
    },
}

export default function () {
    if (!connected) {
        client.connect(GRPC_ADDRESS, {
            plaintext: true,
            timeout: '5s',
        });

        connected = true;
    }

    const response = client.invoke(
        'project.ProductService/GetProduct',
        { id: 1 },
        { timeout: '5s' }
    );

    requests.add(1);

    const message = response?.message || {};

    const payloadMatches =
        String(message.id) === '1' &&
        message.name === 'MacBook Pro M4' &&
        message.category === 'Electronics' &&
        String(message.price) === '25000000' &&
        Number(message.stock) === 10;

    const success =
        response &&
        response.status === grpc.StatusOK &&
        payloadMatches;

    errors.add(!success);

    check(response, {
        'gRPC status is OK': r =>
            r && r.status === grpc.StatusOK,

        'gRPC payload matches': () =>
            payloadMatches,
    });
}
