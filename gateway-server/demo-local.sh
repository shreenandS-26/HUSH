#!/bin/bash
# Simulates 3 phones on one computer. A is far from the gateway; C walks between them.
node relay.js --port 3001 --name A --nodisco & node relay.js --port 3002 --name C --nodisco & node relay.js --port 3003 --name G --gateway --official --nodisco &
wait
