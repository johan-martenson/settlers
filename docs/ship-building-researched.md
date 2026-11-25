Shipyard: exact build-step count

This is now clear from the current source.

A large ship's building site has three progress stages:

PROGRESS_PARTS = {4, 2, 3}

so the displayed stages contain:

4 + 2 + 3 = 9 progress units.

But there is an important off-by-one detail:

++progress;

if(progress > 9)
finish ship;

The site starts at:

progress = 0

Therefore the ship is actually completed on the 10th MakeBuildStep().

Time per step

The shipwright uses:

WORKING_TIME_SHIPS = 70 GF

per large-ship building trip.

So:

70 GF = 2.80 seconds per build step

and:

10 × 70 GF = 700 GF = 28.0 seconds

of actual shipbuilding hammer-work.

But there's travel between every step

After each step the shipwright returns to the shipyard, then goes back out for another step. The shipyard therefore has:

10 × 2.8 s = 28.0 s pure building work

plus:

shipyard → construction point travel
construction point → shipyard travel
the worker's normal waiting period before the next work cycle.

The source explicitly sends him home after each large-ship step.

So 28 seconds is not the elapsed time from start to finished ship.

Small boats

Small boats use the normal nofWorkman production route instead; the special 70-GF large-ship timer is only for large ships.