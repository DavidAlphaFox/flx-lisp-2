/*
 * Copyright (C) 2016 - 2026 Marko Salmela
 *
 * http://fuusio.org
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.fuusio.flx.core.vm

import org.fuusio.flx.Flx
import org.fuusio.flx.FlxUnitTest
import org.fuusio.flx.Program
import org.fuusio.flx.core.Null
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Stopping runaway scripts with [FlxVM.stop] and recovering in the same REPL without recreating the VM. */
class FlxVMCancellationTest : FlxUnitTest() {

    private fun createSessionVm(): FlxVM {
        initVM()
        val sessionCtx = Ctx(parent = Flx.ctx)
        return FlxVM(sessionCtx).also {
            sessionCtx.vm = it
            sessionCtx.program = Program()
            it.start()
        }
    }

    private fun evalWithTimeout(vm: FlxVM, source: String, timeoutMs: Long): Any {
        val scheduler = Executors.newSingleThreadScheduledExecutor()
        val task = scheduler.schedule({ vm.stop() }, timeoutMs, TimeUnit.MILLISECONDS)
        return try {
            vm.evalWithLargeStack(source)
        } finally {
            task.cancel(false)
            scheduler.shutdown()
        }
    }

    @Test
    fun `stop an infinite loop after one second and recover in the same REPL`() {
        val vm = createSessionVm()
        vm.evalWithLargeStack("(val answer 40)")

        val startNanos = System.nanoTime()
        val cancelledResult = evalWithTimeout(vm, "(loop [i 0] (recur (+ i 1)))", 1_000L)
        val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)

        assertEquals(Null, cancelledResult)
        assertTrue(vm.isStopped())
        assertTrue(vm.canStart())
        assertTrue(elapsedMs >= 900L && elapsedMs < 5_000L, "Expected stop near 1s, took ${elapsedMs}ms")

        // Restart the same VM without recreating the interpreter or losing session definitions.
        assertEquals(ExecutionState.STARTED, vm.start())
        assertFalse(vm.isStopped())
        assertEquals(3L, vm.evalWithLargeStack("(+ 1 2)"))
        assertEquals(42L, vm.evalWithLargeStack("(+ answer 2)"))
        assertEquals(10L, vm.evalWithLargeStack("(loop [i 0 sum 0] (if-else (> i 4) sum (recur (+ i 1) (+ sum i))))"))

        vm.stop()
    }

    @Test
    fun `stop an infinite while loop and recover in the same REPL`() {
        val vm = createSessionVm()

        evalWithTimeout(vm, "(while true nil)", 100L)

        assertTrue(vm.isStopped())
        vm.start()
        assertEquals(7L, vm.evalWithLargeStack("(+ 3 4)"))

        vm.stop()
    }

    @Test
    fun `stop an infinite tail-recursive function and recover in the same REPL`() {
        val vm = createSessionVm()

        val result = evalWithTimeout(vm, "(fun spin [i] (recur (+ i 1))) (spin 0)", 100L)

        assertEquals(Null, result)
        assertTrue(vm.isStopped())
        vm.start()
        assertEquals(9L, vm.evalWithLargeStack("(* 3 3)"))

        vm.stop()
    }

    @Test
    fun `remaining top-level forms do not run after stop`() {
        val vm = createSessionVm()
        vm.evalWithLargeStack("(var reached false)")

        evalWithTimeout(vm, "(while true nil) (= reached true)", 100L)

        assertTrue(vm.isStopped())
        vm.start()
        assertEquals(false, vm.evalWithLargeStack("reached"))

        vm.stop()
    }
}
