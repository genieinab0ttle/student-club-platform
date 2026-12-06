#!/usr/bin/env bash
# Four representative tests for the defense; the full suite remains available.
set -euo pipefail
cd "$(dirname "$0")/../backend"
bash mvnw '-Dtest=EventRegistrationTest#completeHttpFlowRequiresApprovalAndEnforcesCapacity+concurrentRegistrationsHaveExactlyOneWinner,MeetingControllerTest#pastDateIsRejected,RoomRequestTest#adjacentTimesCanBothBeApproved' test "$@"
