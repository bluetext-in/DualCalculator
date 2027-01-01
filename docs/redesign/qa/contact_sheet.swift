import AppKit
import Foundation

guard CommandLine.arguments.count >= 4,
      let columns = Int(CommandLine.arguments[2]), columns > 0 else {
    fatalError("Usage: contact_sheet.swift <output.png> <columns> <images...>")
}

let output = CommandLine.arguments[1]
let paths = Array(CommandLine.arguments.dropFirst(3))
let cellWidth = 380
let imageHeight = 760
let labelHeight = 30
let cellHeight = imageHeight + labelHeight
let margin = 20
let rows = (paths.count + columns - 1) / columns
let width = columns * cellWidth + (columns + 1) * margin
let height = rows * cellHeight + (rows + 1) * margin
let bitmap = NSBitmapImageRep(
    bitmapDataPlanes: nil,
    pixelsWide: width,
    pixelsHigh: height,
    bitsPerSample: 8,
    samplesPerPixel: 4,
    hasAlpha: true,
    isPlanar: false,
    colorSpaceName: .deviceRGB,
    bytesPerRow: 0,
    bitsPerPixel: 0
)!

NSGraphicsContext.saveGraphicsState()
let context = NSGraphicsContext(bitmapImageRep: bitmap)!
NSGraphicsContext.current = context
NSColor(calibratedRed: 0.025, green: 0.035, blue: 0.065, alpha: 1).setFill()
NSBezierPath(rect: NSRect(x: 0, y: 0, width: width, height: height)).fill()

for (index, path) in paths.enumerated() {
    guard let image = NSImage(contentsOfFile: path) else {
        fatalError("Cannot read image: \(path)")
    }
    let column = index % columns
    let row = index / columns
    let x = margin + column * cellWidth
    let top = height - margin - row * cellHeight
    let label = URL(fileURLWithPath: path).deletingPathExtension().lastPathComponent
    (label as NSString).draw(
        at: NSPoint(x: x + 8, y: top - labelHeight + 7),
        withAttributes: [.font: NSFont.systemFont(ofSize: 14, weight: .bold),
                         .foregroundColor: NSColor.white]
    )
    let target = NSRect(x: x, y: top - cellHeight, width: cellWidth, height: imageHeight)
    NSColor.black.setFill()
    NSBezierPath(rect: target).fill()
    image.draw(in: target.insetBy(dx: 10, dy: 4))
}

context.flushGraphics()
NSGraphicsContext.restoreGraphicsState()
let data = bitmap.representation(using: .png, properties: [:])!
try data.write(to: URL(fileURLWithPath: output))
print("Wrote \(output): \(width)x\(height), \(paths.count) captures")
